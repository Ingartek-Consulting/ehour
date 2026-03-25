package net.rrm.ehour.ui.common.chart

import com.google.gson._
import java.lang.reflect.Type
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object GsonSerializer {
  val formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

  def create: Gson =
    new GsonBuilder()
      .registerTypeAdapter(classOf[LocalDate], new LocalDateSerializer)
      .create()
}

class LocalDateSerializer extends JsonSerializer[LocalDate] {
  override def serialize(d: LocalDate, typeOfSrc: Type, context: JsonSerializationContext): JsonElement =
    new JsonPrimitive(GsonSerializer.formatter.format(d))
}
