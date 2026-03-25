package net.rrm.ehour.ui.manage.lock

import java.text.SimpleDateFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.{Date, Locale}

import net.rrm.ehour.domain.TimesheetLock
import net.rrm.ehour.ui.common.model.AdminBackingBeanImpl
import net.rrm.ehour.util.DateUtil

class LockAdminBackingBean(val lock: TimesheetLock) extends AdminBackingBeanImpl[TimesheetLock] {
  override def getDomainObject: TimesheetLock = lock

  def getLock = lock

  def isNew: Boolean = lock.getPK == null

  def updateName(formattingLocale: Locale): LockAdminBackingBean = {
    lock.setName(LockAdminBackingBean.determineName(lock.getDateStart, lock.getDateEnd, formattingLocale))
    this
  }

  override def isDeletable: Boolean = !isNew
}

object LockAdminBackingBean {
  def determineName(startDate: Date, endDate: Date, formattingLocale: Locale): String = {
    def formatForMonth(date: Date): String = {
      val localDate = date.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
      DateTimeFormatter.ofPattern("MMMM, yyyy").withLocale(formattingLocale).format(localDate)
    }

    if (startDate == null && endDate == null) {
      ""
    } else if (startDate == null) {
      formatForMonth(endDate)
    } else if (endDate == null) {
      formatForMonth(startDate)
    } else {
      val start = startDate.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
      val end = endDate.toInstant.atZone(ZoneId.systemDefault()).toLocalDate

      val days = ChronoUnit.DAYS.between(start, end).toInt
      days / 7 match {
        case 0 | 1 => "Week %s".format(start.format(DateTimeFormatter.ofPattern("w, yyyy").withLocale(formattingLocale)))
        case 3 | 4 | 5 => formatForMonth(startDate)
        case 11 | 12 | 13 => "Q%d, %d".format((start.getMonthValue / 3) + 1, start.getYear)
        case _ =>
          val formatter = new SimpleDateFormat(DateUtil.getPatternForDateLocale(formattingLocale), formattingLocale)
          "%s - %s".format(formatter.format(startDate), formatter.format(endDate))
      }
    }
  }
}
