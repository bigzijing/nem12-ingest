package models

import models.{RecordType, ThreeHundred, TwoHundred}
import munit.FunSuite

import java.time.{LocalDate, LocalDateTime}

class MeterReadingFanOutSuite extends FunSuite {

  val frozenDate: LocalDate = LocalDate.parse("2026-10-27")
  val test200 = TwoHundred(200, "NEM200_TEST", "NEM200_TEST_CONFIG", None, "NEM200_TEST_SUFFIX", None, None, "NEM200_TEST_UOM", 15, frozenDate.atStartOfDay())
  val test300String = "300,20050304,0,0,0,0,0,0,0,0,0,0,0,0,0.461,0.415,0.778,0.940,1.191,1.345,1.390,1.222,1.134,1.207,0.877,1.655,1.099,1.625,1.010,0.950,1.255,0.635,0.956,0.880,0.660,0.810,0.878,0.778,0.643,0.838,0.812,0.490,0.598,0.811,0.572,0.417,0.707,0.670,0.290,0.355,A,,,20050310121004,"

  def make300(values: List[BigDecimal])(intervalDate: LocalDate = frozenDate): ThreeHundred =
    ThreeHundred(300, intervalDate, values, "NEM300_TEST_QM", None, None, None, None)

  test("a 300 without a 200 context is always a left") {
    assert(RecordType.fromHeadOfNEMLine("300", test300String.split(",").toList)(None).isLeft)
  }

  List(5, 15, 30).foreach { interval =>
    test(s"$interval-min intervals fan out to ${1440 / interval} readings") {
      checkFanOut(interval, frozenDate)
    }
  }

  private def checkFanOut(intervalLength: Int, date: LocalDate): Unit =
    val n = 1440 / intervalLength
    val meterValues = (1 to n).map(i => BigDecimal(i) / 1000).toList
    val meterReadings = make300(meterValues)(date).toMeterReadingWith(test200.copy(intervalLength = intervalLength))

    assertEquals(meterReadings.size, n, "only 1 reading per interval")
    assertEquals(meterReadings.head.timestamp, date.atStartOfDay().plusMinutes(intervalLength), "first reading is interval minutes past start of day")
    assertEquals(meterReadings.last.timestamp, date.plusDays(1).atStartOfDay(), "last reading is midnight of next day")
    assertEquals(meterReadings.map(_.nmi).toSet, Set(test200.nmi), "all meter readings carry the nmi value from the contextual 200")
    assertEquals(meterReadings.map(_.consumption), meterValues, "values are preserved in order")


}
