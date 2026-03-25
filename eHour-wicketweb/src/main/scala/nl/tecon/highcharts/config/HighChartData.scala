package nl.tecon.highcharts.config

import java.time.{Instant, LocalDate, ZoneOffset}

import scala.collection.Seq
import scala.language.implicitConversions


case class ValuePoint[V](givenValue: V)

sealed class KeyValuePoint[K, V](val givenKey: K, val givenValue: V)

case class FloatValue(key: Float, value: Float) extends KeyValuePoint[Float, Float](key, value)

case class DateFloatValue(date: LocalDate, value: Float) extends KeyValuePoint[LocalDate, Float](date, value) {
  def <(other: DateFloatValue): Boolean = date.isBefore(other.date)
}

sealed abstract class AbstractSeries[T] {
  def preProcess(): AbstractSeries[_] = this
}

case class Series[T](name: Option[String] = None,
                     data: Iterable[T],
                     yAxis: Option[Int] = None) extends AbstractSeries[T]


case class SparseDateSeries(name: Option[String] = None,
                            data: Seq[DateFloatValue],
                            dateStart: Option[LocalDate] = None,
                            dateEnd: Option[LocalDate] = None,
                            yAxis: Option[Int] = None) extends AbstractSeries[DateFloatValue] {
  override def preProcess(): Series[Float] = {
    val groupedByDate = data groupBy (_.date)

    val dateTuplesWithSummedValues = groupedByDate.keys.toSeq.sortWith(_.isBefore(_)) map (k =>
      (k, groupedByDate.getOrElse(k, Seq()).foldLeft(0f)(_ + _.value))
    )

    val dateMappedValues = dateTuplesWithSummedValues.toMap

    val startDate = dateStart.getOrElse(dateTuplesWithSummedValues.head._1)
    val endDate = dateEnd.getOrElse(dateTuplesWithSummedValues.last._1)

    def padSeriesData(date: LocalDate, paddedSeries: List[Float] = List()): Seq[Float] = {
      if (date.isAfter(endDate)) {
        paddedSeries.reverse
      } else {
        padSeriesData(date.plusDays(1), dateMappedValues.getOrElse(date, 0f) :: paddedSeries)
      }
    }

    val paddedSeriesData = padSeriesData(startDate)

    Series[Float](name, paddedSeriesData, yAxis)
  }
}
