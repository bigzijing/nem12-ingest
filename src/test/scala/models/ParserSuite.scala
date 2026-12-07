package models

import munit.FunSuite
import utils.Utils.splitByComma

import java.time.LocalDateTime

class ParserSuite extends FunSuite {

  private def makeDummy200StrWith(intervalLen: String): String =
    s"200,NEM1201009,E1E2,1,E1,N1,01009,kWh,$intervalLen,20050610"

  private def makeDummy300StrWith(n: Int, date: String = "20050301", tail: String = "A,,,20050310121004,20050310182204"): String =
    val intervalStrs = (1 to n).map(i => f"0.$i%03d").mkString(",")
    s"300,$date,$intervalStrs,$tail"


  private val valid200Raw = makeDummy200StrWith("30")
  private val valid200Parsed: TwoHundred = parse(valid200Raw, None) match
    case Right(twoHundred: TwoHundred) => twoHundred
    case other => throw new Exception(s"expected 200 record, got $other")


  private def parse(line: String, twoHundredOpt: Option[TwoHundred]): Either[String, RecordType] =
    val fields = splitByComma(line)
    RecordType.fromHeadOfNEMLine(fields.head, fields)(twoHundredOpt)

  private def get300(line: String, twoHundredOpt: Option[TwoHundred]): ThreeHundred =
    parse(line, twoHundredOpt) match
      case Right(threeHundred: ThreeHundred) => threeHundred
      case other => fail(s"expected 300 record, got $other")


  List("100", "200", "300", "400", "500", "900", "950", "NaN", "")
    .foreach { ind =>
      test(s"malformed indicator $ind yields a Left and doesn't throw") {
        assert(parse(s"$ind,too,few,arguments,here", None).isLeft)
      }
    }

  test("200: valid record parses and carries nmi, intervalLength and uom") {
    assertEquals(valid200Parsed.nmi, "NEM1201009")
    assertEquals(valid200Parsed.intervalLength, 30)
    assertEquals(valid200Parsed.uom, "kWh")
  }

  List("0", "1", "1.2", "99", "NaN", "").foreach { invalid =>
    test(s"200: interval length '$invalid' is rejected") {
      assert(parse(makeDummy200StrWith(invalid), None).isLeft, s"value tested: $invalid")
    }
  }

  test("300: with no prior 200 context is rejected") {
    assert(parse(makeDummy300StrWith(48), None).isLeft)
  }

  List(5, 15, 30).foreach { mins =>
    val n = 1440 / mins
    test(s"300: $n values parse under a $mins-min 200") {
      val twoHundred = parse(makeDummy200StrWith(mins.toString), None) match
        case Right(t: TwoHundred) => t
        case other => fail(s"200 fixture failed for $mins: $other")
      assertEquals(get300(makeDummy300StrWith(n), Some(twoHundred)).intervalValues.size, n)
    }
  }

  test("300: one value too few is rejected") {
    assert(parse(makeDummy300StrWith(47), Some(valid200Parsed)).isLeft)
  }

  test("300: one value too many is rejected") {
    assert(parse(makeDummy300StrWith(49), Some(valid200Parsed)).isLeft)
  }

  test("300: non-numeric interval value is rejected") {
    assert(parse(makeDummy300StrWith(48).replaceFirst("0\\.001", "NOTANUMBER"), Some(valid200Parsed)).isLeft)
  }

  test("300: unparseable intervalDate is rejected") {
    assert(parse(makeDummy300StrWith(48, date = "2005XX01"), Some(valid200Parsed)).isLeft)
  }

  test("300: empty msatsLoadDateTime parses as None") {
    val r = get300(makeDummy300StrWith(48, tail = "A,,,20050310121004,"), Some(valid200Parsed))
    assertEquals(r.msatsLoadDateTime, None)
    assertEquals(r.updateDateTime, Some(LocalDateTime.parse("2005-03-10T12:10:04")))
  }

  test("300: negative interval value is accepted") {
    val r = get300(makeDummy300StrWith(48).replaceFirst("0\\.001", "-0.500"), Some(valid200Parsed))
    assertEquals(r.intervalValues.head, BigDecimal("-0.500"))
  }

}
