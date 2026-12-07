package utils

import models.MeterReading

import java.time.format.DateTimeFormatter

object PostgresRenderer:
  private val TsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

  def render(readings: Seq[MeterReading]): String =
    if readings.isEmpty then ""
    else
      val values = readings
        .map(m => s"  ('${m.nmi}', '${TsFmt.format(m.timestamp)}', ${m.consumption.bigDecimal.toPlainString})")
        .mkString(",\n")

      s"""INSERT INTO meter_readings ("nmi", "timestamp", "consumption") VALUES
         |$values;
         |""".stripMargin

