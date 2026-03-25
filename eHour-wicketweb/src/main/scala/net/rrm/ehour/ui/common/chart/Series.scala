package net.rrm.ehour.ui.common.chart

import java.time.LocalDate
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

case class Series[T](name: String = "",
                     data: Iterable[T],
                     yAxis: Option[Int] = None) extends AbstractSeries[T]

case class SparseDateSeries(name: String = "",
                            data: Seq[DateFloatValue],
                            dateStart: LocalDate,
                            dateEnd: LocalDate,
                            yAxis: Option[Int] = None,
                            dateIncrease: LocalDate => LocalDate = _.plusDays(1)) extends AbstractSeries[DateFloatValue] {
  override def preProcess(): Series[Float] = {
    val groupedByDate = data groupBy (_.date)

    val dateTuplesWithSummedValues = groupedByDate.keys.toSeq.sortWith(_.isBefore(_)) map (k =>
      (k, groupedByDate.getOrElse(k, Seq()).foldLeft(0f)(_ + _.value))
    )

    val dateMappedValues = dateTuplesWithSummedValues.toMap

    def padSeriesData(date: LocalDate, paddedSeries: List[Float] = List()): Seq[Float] = {
      if (date.isAfter(dateEnd)) {
        paddedSeries.reverse
      } else {
        padSeriesData(dateIncrease(date), dateMappedValues.getOrElse(date, 0f) :: paddedSeries)
      }
    }

    val paddedSeriesData = padSeriesData(dateStart)

    Series[Float](name, paddedSeriesData, yAxis)
  }
}
