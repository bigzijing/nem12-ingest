package writer

import models.MeterReading

trait MeterReadingWriter extends AutoCloseable:

  def writeMeterReadings(meterReadings: Seq[MeterReading]): Unit

  def close(): Unit = ()
