package writer

import models.MeterReading

trait MeterReadingWriter:
  def writePostgresStatementsFor(meterReadings: Seq[MeterReading]): String =

    val values = meterReadings
      .map(m => s"(${m.nmi}, ${m.timestamp}, ${m.consumption.bigDecimal.toPlainString})")
      .mkString(",\n")

    s"""INSERT INTO meter_readings (nmi, timestamp, consumption) VALUES
       |  $values
       |""".stripMargin

  def write(meterReadings: String): Unit

  def writeMeterReadings(meterReadings: Seq[MeterReading]): Unit = write(writePostgresStatementsFor(meterReadings))