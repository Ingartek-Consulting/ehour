package net.rrm.ehour.util

import java.time.{DayOfWeek, LocalDate}
import net.rrm.ehour.data.DateRange

import java.util.Date

object JodaDateUtil {

  def findWorkDays(dateRange: DateRange): List[LocalDate] = {
    val start = toLocalDate(dateRange.getDateStart)
    val end = toLocalDate(dateRange.getDateEnd)
    val dates = enumerate(start, end)
    dates.filterNot(isWeekend)
  }

  def isWeekend(p: LocalDate): Boolean =
    p.getDayOfWeek == DayOfWeek.SATURDAY || p.getDayOfWeek == DayOfWeek.SUNDAY

  // returns an enumeration of all dates between start and end, including start and end
  def enumerate(start: LocalDate, end: LocalDate): List[LocalDate] = {

    def aggregate(xs: List[LocalDate], currentDate: LocalDate): List[LocalDate] = {
      if (currentDate.isAfter(end)) {
        xs
      } else {
        aggregate(currentDate :: xs, currentDate.plusDays(1))
      }
    }

    aggregate(Nil, start).reverse
  }

  private def toLocalDate(date: Date): LocalDate =
    date.toInstant.atZone(java.time.ZoneId.systemDefault()).toLocalDate
}
