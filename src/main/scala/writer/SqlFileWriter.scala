package writer

import utils.PostgresRenderer

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.{Files, Path}

class SqlFileWriter(file: String) extends MeterReadingWriter {

  private val out = Files.newBufferedWriter(Path.of(file), UTF_8)

  def writeMeterReadings(meterReadings: Seq[models.MeterReading]): Unit =
    if meterReadings.isEmpty then ()
    else
      out.write(PostgresRenderer.render(meterReadings) + "\n")

  override def close(): Unit = out.close()

}
