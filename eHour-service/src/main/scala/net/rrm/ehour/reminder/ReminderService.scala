package net.rrm.ehour.reminder

import java.time.format.DateTimeFormatter
import java.time.{DayOfWeek, LocalDate, ZoneId}
import java.util.Date

import net.rrm.ehour.config.EhourConfig
import net.rrm.ehour.data.DateRange
import net.rrm.ehour.domain._
import net.rrm.ehour.mail.service._
import net.rrm.ehour.persistence.mail.dao.MailLogDao
import net.rrm.ehour.persistence.timesheet.dao.TimesheetDao
import net.rrm.ehour.project.service.ProjectAssignmentService
import net.rrm.ehour.timesheet.service.TimesheetLockService
import net.rrm.ehour.user.service.UserService
import net.rrm.ehour.util.JodaDateUtil
import org.apache.commons.lang3.StringUtils
import org.apache.logging.log4j.LogManager
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

import scala.collection.mutable
import scala.jdk.CollectionConverters._

@Service
class ReminderService @Autowired()(config: EhourConfig, userFinder: IFindUsersWithoutSufficientHours, mailMan: MailMan, mailLogDao: MailLogDao) {
  private final val LOGGER = LogManager.getLogger(classOf[ReminderService])
  private final val Formatter = DateTimeFormatter.ofPattern("yyyyMMdd")

  @Transactional
  def sendReminderMail(): Unit = {
    val minimumHours = config.getReminderMinimalHours

    def determineMailEvent() = {
      val end = LocalDate.now()
      val start = end.minusDays(6)
      val startFormatted = start.format(Formatter)
      val endFormatted = end.format(Formatter)

      s"Reminder for $startFormatted-$endFormatted not $minimumHours hours"
    }

    def hasMailBeenSent(mailTo: String, mailEvent: String) = mailLogDao.find(mailTo, mailEvent).size > 0

    if (config.isReminderEnabled) {
      val usersToRemind = userFinder.findUsersWithoutSufficientHours(minimumHours, config.getCompleteDayHours)

      LOGGER.info(s"Mail reminder job running, will remind ${usersToRemind.size} users.")

      for (user <- usersToRemind) {
        val mailEvent = s"${user.getUserId}:${determineMailEvent()}"

        val callback: CallBack = (mail, success) => {
          val mailLog = new MailLog
          mailLog.setTimestamp(new Date)
          mailLog.setSuccess(success)
          mailLog.setMailTo(mail.to.getEmail)
          mailLog.setMailEvent(mailEvent)
          mailLogDao.persist(mailLog)
        }

        if (StringUtils.isBlank(user.getEmail)) {
          LOGGER.warn(s"Trying to send reminder mail to ${user.getFullName} but no email address is entered.")
        } else if (hasMailBeenSent(user.getEmail, mailEvent)) {
          LOGGER.info(s"Mail to ${user.getFullName} (${user.getEmail}) about $mailEvent was already sent.")
        } else {
          val body = enrichMailBody(user)

          val mail = Mail(user, config.getReminderCC, config.getReminderSubject, body)

          mailMan.deliver(mail = mail, postDeliverCallBack = callback)
        }
      }
    }
  }

  private[reminder] def enrichMailBody(user: User): String = {
    val fullName = user.getFirstName + " " + user.getLastName
    val template = config.getReminderBody

    if (StringUtils.isNotBlank(template))
      template.replace("$name", fullName)
    else
      template
  }
}

@Service
class IFindUsersWithoutSufficientHours @Autowired()(userService: UserService,
                                                    timesheetDao: TimesheetDao,
                                                    projectAssignmentService: ProjectAssignmentService,
                                                    lockService: TimesheetLockService) {
  @Transactional
  def findUsersWithoutSufficientHours(minimumHours: Int, workHoursPerDay: Float): List[User] = {

    val reminderEndDate = LocalDate.now()
    val reminderStartDate = reminderEndDate.minusWeeks(1).plusDays(1)

    val correctedMinimumHours = subtractLockedDaysFromMinimumHours(minimumHours, workHoursPerDay, reminderStartDate, reminderEndDate)

    val activeUsers = findActiveUsersWithAssignments(reminderStartDate, reminderEndDate)

    val timesheetEntriesInRange = timesheetDao.getTimesheetEntriesInRange(
      new DateRange(toDate(reminderStartDate), toDate(reminderEndDate)))

    val entriesByUser: Map[User, mutable.Buffer[TimesheetEntry]] =
      timesheetEntriesInRange.asScala.groupBy(_.getEntryId.getProjectAssignment.getUser)
    val entriesByActiveUsers = entriesByUser.view.filterKeys(activeUsers.contains).toMap
    val hoursPerUser: Map[User, Float] =
      entriesByActiveUsers.map(f => (f._1, f._2.foldLeft(0f)(_ + _.getHours))).toMap

    val userNotMeetingMinimalHours: Map[User, Float] = hoursPerUser.filter(p => p._2 < correctedMinimumHours)

    val usersWithoutAnyHours: Set[User] = activeUsers.toSet.diff(entriesByUser.keySet)

    usersWithoutAnyHours.toList ++ userNotMeetingMinimalHours.keySet.toList
  }

  private def toDate(localDate: LocalDate): Date =
    Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant)

  private def subtractLockedDaysFromMinimumHours(minimumHours: Int, workHoursPerDay: Float,
                                                  reminderStartDate: LocalDate, reminderEndDate: LocalDate): Int = {
    val lockedDatesInRange = lockService.findLockedDatesInRange(toDate(reminderStartDate), toDate(reminderEndDate))

    val correction = lockedDatesInRange.foldLeft(0f)((v, dateRange) =>
      v + (JodaDateUtil.findWorkDays(dateRange).size * workHoursPerDay))

    Math.ceil(minimumHours - correction).toInt
  }

  private def findActiveUsersWithAssignments(reminderStartDate: LocalDate, reminderEndDate: LocalDate): List[User] = {
    def toWeekDays(t: (LocalDate, LocalDate)): List[DayOfWeek] =
      JodaDateUtil.enumerate(t._1, t._2).map(_.getDayOfWeek)

    val reminderWeekDays = toWeekDays(reminderStartDate, reminderEndDate)

    def coversReminderDays(ds: List[(LocalDate, LocalDate)]): Boolean = {
      val boundedDs = ds.map(t =>
        (if (t._1.isBefore(reminderStartDate)) reminderStartDate else t._1,
          if (t._2.isAfter(reminderEndDate)) reminderEndDate else t._2))

      val joinedWeekDays = boundedDs.flatMap(toWeekDays).toSet
      joinedWeekDays.foldLeft(0)(_ + _.getValue) == reminderWeekDays.foldLeft(0)(_ + _.getValue)
    }

    val activeUsers = userService.getUsers(UserRole.USER).asScala.toList

    activeUsers.filter(u => {
      val assignments = projectAssignmentService.getProjectAssignmentsForUser(
        u.getUserId, new DateRange(toDate(reminderStartDate), toDate(reminderEndDate)))

      val assignmentDates = assignments.asScala.toList.map(a => {
        val s = if (a.getDateStart == null) reminderStartDate
                else a.getDateStart.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
        val e = if (a.getDateEnd == null) reminderEndDate
                else a.getDateEnd.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
        (s, e)
      })
      coversReminderDays(assignmentDates)
    })
  }
}
