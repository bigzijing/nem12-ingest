package writer

import models.MeterReading
import munit.FunSuite
import utils.PostgresRenderer

import java.time.LocalDateTime
import java.util.UUID

class PostgresRendererSuite extends FunSuite {

  private def reading(timestampStr: String, consumptionStr: String): MeterReading =
    MeterReading(UUID.randomUUID(), "NEM120119", LocalDateTime.parse(timestampStr), BigDecimal(consumptionStr))

  private val frozenDate1 = "2026-10-27T00:30"
  private val frozenDate2 = "2026-06-28T03:00"

  private val consumption1 = "0.461"
  private val consumption2 = "0.810"

  private val twoReadings: Seq[MeterReading] =
    Seq(
      reading(frozenDate1, consumption1),
      reading(frozenDate2, consumption2)
    )

  test("renders a multi-row insert with quoting and semicolon clause") {

    val expected =
      """INSERT INTO meter_readings ("nmi", "timestamp", "consumption") VALUES
        |  ('NEM120119', '2026-10-27 00:30:00', 0.461),
        |  ('NEM120119', '2026-06-28 03:00:00', 0.810)
        |ON CONFLICT ("nmi", "timestamp") DO UPDATE SET "consumption" = EXCLUDED."consumption";
        |""".stripMargin

    assertNoDiff(PostgresRenderer.render(twoReadings), expected)
  }

  test("empty input renders an empty string") {
    assertEquals(PostgresRenderer.render(Seq.empty), "")
  }

}