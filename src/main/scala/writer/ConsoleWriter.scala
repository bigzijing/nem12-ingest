package writer

class ConsoleWriter extends MeterReadingWriter {

  def write(meterReadings: String): Unit =
    println(meterReadings)
}
