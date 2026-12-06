package writer

import utils.PostgresRenderer

class ConsoleWriter extends MeterReadingWriter {

  def writeMeterReadings(meterReadings: Seq[models.MeterReading]): Unit = println(PostgresRenderer.render(meterReadings))
}
