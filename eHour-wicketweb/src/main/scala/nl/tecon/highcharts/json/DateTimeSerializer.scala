package nl.tecon.highcharts.json

import com.fasterxml.jackson.core.JsonGenerator
import com.fasterxml.jackson.databind.{JsonSerializer, SerializerProvider}
import java.time.LocalDate

class LocalDateJsSerializer extends JsonSerializer[LocalDate] {
  override def serialize(d: LocalDate, gen: JsonGenerator, serializers: SerializerProvider): Unit = {
    gen.writeString("Date.UTC(%d,%d,%d)".format(d.getYear, d.getMonthValue - 1, d.getDayOfMonth))
  }
}
