package net.rrm.ehour.timesheet.service

import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.{LocalDate, ZoneId}
import java.util.Date
import java.{util => ju}

import com.google.common.collect.Lists
import net.rrm.ehour.data.DateRange
import net.rrm.ehour.domain.{Project, TimesheetEntry, TimesheetLock, User}
import net.rrm.ehour.persistence.timesheet.dao.TimesheetDao
import net.rrm.ehour.persistence.timesheetlock.dao.TimesheetLockDao
import net.rrm.ehour.util._
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

import scala.language.implicitConversions
import scala.jdk.CollectionConverters._

trait TimesheetLockService {
  def createNew(name: Option[String] = None, startDate: Date, endDate: Date, excludedUsers: ju.List[User]): TimesheetLock

  def updateExisting(id: Int, startDate: Date, endDate: Date, name: String, excludedUsers: ju.List[User]): TimesheetLock

  def deleteLock(id: Int): Unit

  def findAll(): List[TimesheetLock]

  def find(id: Int): Option[TimesheetLock]

  def findLockedDatesInRange(startDate: Date, endDate: Date): Seq[DateRange]

  def findLockedDatesInRange(startDate: Date, endDate: Date, user: User): Seq[DateRange]

  def isRangeLocked(startDate: Date, endDate: Date, user: User): Boolean

  def findAffectedUsers(startDate: Date, endDate: Date, excludedUsers: Seq[User]): Seq[AffectedUser]
}

object TimesheetLockService {
  def timesheetLockToLockedTimesheetList(xs: ju.List[TimesheetLock]): List[TimesheetLock] = toScala(xs)

  def intervalToJavaDates(xs: Seq[DateRange]): ju.List[Date] = {
    def dateToLocalDate(d: Date): LocalDate = d.toInstant.atZone(ZoneId.systemDefault()).toLocalDate

    def inc(d: LocalDate, range: DateRange, l: List[Date]): List[Date] = {
      val end = dateToLocalDate(range.getDateEnd)
      if (!d.isAfter(end))
        inc(d.plusDays(1), range, Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant) :: l)
      else
        l.reverse
    }

    toJava(xs.flatMap(r => inc(dateToLocalDate(r.getDateStart), r, Nil)).toList)
  }

  def isRangeLocked(startDate: Date, endDate: Date, lockedDates: Seq[DateRange]): Boolean = {
    val sLocal = startDate.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
    val eLocal = endDate.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
    lockedDates.size == 1 && {
      val r = lockedDates.head
      val rStart = r.getDateStart.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
      val rEnd = r.getDateEnd.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
      rStart == sLocal && rEnd == eLocal
    }
  }
}

@Service("timesheetLockService")
class TimesheetLockServiceSpringImpl @Autowired()(lockDao: TimesheetLockDao, timesheetDao: TimesheetDao) extends TimesheetLockService {

  @Transactional
  override def createNew(optionalName: Option[String] = None, startDate: Date, endDate: Date, excludedUsers: ju.List[User] = Lists.newArrayList()): TimesheetLock = {
    val lock = optionalName match {
      case Some(name) => new TimesheetLock(startDate, endDate, name, excludedUsers)
      case None => new TimesheetLock(startDate, endDate, excludedUsers)
    }

    lockDao.persist(lock)

    lock
  }

  @Transactional
  override def updateExisting(id: Int, startDate: Date, endDate: Date, name: String, excludedUsers: ju.List[User]): TimesheetLock = {
    val lock = new TimesheetLock(id, startDate, endDate, name, excludedUsers)
    lockDao.persist(lock)
  }

  @Transactional
  def deleteLock(id: Int): Unit = {
    lockDao.deleteOnId(id)
  }

  private[service] def determineName(startDate: Date, endDate: Date): String = {
    val start = startDate.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
    val end = endDate.toInstant.atZone(ZoneId.systemDefault()).toLocalDate

    val days = ChronoUnit.DAYS.between(start, end).toInt
    days / 7 match {
      case 1 => "Week %s".format(start.format(DateTimeFormatter.ofPattern("w, yyyy")))
      case 4 | 5 => start.format(DateTimeFormatter.ofPattern("MMMM, yyyy"))
      case 11 | 12 | 13 => "Quarter %d, %d".format((start.getMonthValue / 3) + 1, start.getYear)
      case _ => "%s - %s".format(
        start.format(DateTimeFormatter.ofPattern("dd MM yyyy")),
        end.format(DateTimeFormatter.ofPattern("dd MM yyyy")))
    }
  }

  override def findAll(): List[TimesheetLock] = toScala(lockDao.findAll())

  override def find(id: Int): Option[TimesheetLock] = lockDao.findById(id) match {
    case timesheetLock: TimesheetLock => Some(timesheetLock)
    case null => None
  }

  override def findLockedDatesInRange(startDate: Date, endDate: Date): Seq[DateRange] =
    mergeDatesToIntervals(startDate, endDate, lockDao.findMatchingLock(startDate, endDate))

  override def findLockedDatesInRange(startDate: Date, endDate: Date, user: User): Seq[DateRange] = {
    val locks = lockDao.findMatchingLock(startDate, endDate)
    val filteredLocks: ju.List[TimesheetLock] = locks.asScala.filterNot(_.getExcludedUsers.contains(user)).asJava
    mergeDatesToIntervals(startDate, endDate, filteredLocks)
  }

  override def isRangeLocked(startDate: Date, endDate: Date, user: User): Boolean =
    TimesheetLockService.isRangeLocked(startDate, endDate, findLockedDatesInRange(startDate, endDate, user))

  private def mergeDatesToIntervals(startDate: Date, endDate: Date, locks: ju.List[TimesheetLock]): Seq[DateRange] = {
    val requestedRange = new DateRange(startDate, endDate)
    val lockRanges = locks.asScala.map(l => new DateRange(l.getDateStart, l.getDateEnd)).toList

    // Find overlapping ranges
    val overlapping = lockRanges.filter(r => requestedRange.overlaps(r)).map { r =>
      // Intersect with requested range
      val intStart = if (r.getDateStart.before(requestedRange.getDateStart)) requestedRange.getDateStart else r.getDateStart
      val intEnd = if (r.getDateEnd.after(requestedRange.getDateEnd)) requestedRange.getDateEnd else r.getDateEnd
      new DateRange(intStart, intEnd)
    }

    // Merge overlapping intervals
    def mergeRanges(current: DateRange, stack: Seq[DateRange], merged: Seq[DateRange]): Seq[DateRange] = {
      stack match {
        case (x +: xs) if current.overlaps(x) || !current.getDateEnd.before(x.getDateStart) =>
          val mergedEnd = if (current.getDateEnd.after(x.getDateEnd)) current.getDateEnd else x.getDateEnd
          mergeRanges(new DateRange(current.getDateStart, mergedEnd), xs, merged)
        case (x +: xs) => mergeRanges(x, xs, current +: merged)
        case Seq() => current +: merged
      }
    }

    (overlapping.sortWith((a, b) => a.getDateStart.before(b.getDateStart)) match {
      case (x :: xs) => mergeRanges(x, xs, Seq())
      case xs => xs
    }).reverse
  }

  def findAffectedUsers(startDate: Date, endDate: Date, excludedUsers: Seq[User]): Seq[AffectedUser] = {
    val xs = toScala(timesheetDao.getTimesheetEntriesInRange(new DateRange(startDate, endDate)))

    val entriesPerUser: Map[User, List[TimesheetEntry]] = xs.groupBy(_.getEntryId.getProjectAssignment.getUser)

    val filteredUsers = entriesPerUser.filterNot(p => excludedUsers.contains(p._1))

    (for ((k, v) <- filteredUsers) yield {

      val byProject: Map[Project, List[TimesheetEntry]] = v.groupBy(_.getPK.getProjectAssignment.getProject)

      val aggregatedProjects: Map[Project, Float] = for ((p, xs) <- byProject) yield {
        (p, xs.foldLeft(0f)(_ + _.getHours))
      }

      AffectedUser(k, aggregatedProjects)
    }).toSeq.sortWith((a, b) => a.user.compareTo(b.user) < 0)
  }
}

case class AffectedUser(user: User = null, projects: Map[Project, Float] = Map()) {
  def getJavaProjects = toJava(projects.toList)

  def getUser = user

  def hoursBooked = projects.foldLeft(0f)(_ + _._2)
}
