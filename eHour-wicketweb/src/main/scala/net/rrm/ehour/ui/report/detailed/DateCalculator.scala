package net.rrm.ehour.ui.report.detailed

import java.time.{DayOfWeek, LocalDate, ZoneId}
import java.util.Date

object DateCalculator {
  def toWeekStart(date: Date)(implicit weekStart: Int): LocalDate = {
    val original = date.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
    // weekStart is Calendar day-of-week (Calendar.MONDAY=2, SUNDAY=1)
    // ISO DayOfWeek: MONDAY=1..SUNDAY=7
    val isoDayOfWeek = if (weekStart == 1) DayOfWeek.SUNDAY.getValue else weekStart - 1
    val targetDow = DayOfWeek.of(if (isoDayOfWeek == 0) 7 else isoDayOfWeek)
    val shifted = original.`with`(java.time.temporal.TemporalAdjusters.previousOrSame(targetDow))

    if (shifted.isAfter(original))
      shifted.minusDays(7)
    else
      shifted
  }

  def toMonthStart(date: Date): LocalDate =
    date.toInstant.atZone(ZoneId.systemDefault()).toLocalDate.withDayOfMonth(1)

  def inQuarter(month: Int): Int = month / 3 + (if ((month % 3) > 0) 1 else 0)

  def toQuarterStart(date: Date): LocalDate = {
    val localDate = date.toInstant.atZone(ZoneId.systemDefault()).toLocalDate
    val q = inQuarter(localDate.getMonthValue)
    LocalDate.of(localDate.getYear, ((q - 1) * 3) + 1, 1)
  }

  def toYearStart(date: Date): LocalDate =
    date.toInstant.atZone(ZoneId.systemDefault()).toLocalDate.withDayOfYear(1)
}
