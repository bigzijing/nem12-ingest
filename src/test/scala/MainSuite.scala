import munit.FunSuite
import utils.Utils.{splitByComma, withRows}

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.{Files, Path}

class MainSuite extends FunSuite:

  private val valid200 = "200,NEM1201009,E1E2,1,E1,N1,01009,kWh,30,20050610"
  private val bad200 = "200,NEM1201010,E1E2,2,E2,,01009,kWh,7,20050610"

  private def make300Line(date: String): String =
    val values = (1 to 48).map(i => f"0.$i%03d").mkString(",")
    s"300,$date,$values,A,,,20050310121004,20050310182204"

  private def getEmittedSeq(lines: List[String]): Seq[Emitted] =
    getReadingsFor(lines.map(splitByComma).iterator).toList

  private val sampleFile = Path.of("src/test/resources/sample.csv")
  private val expectedFile = Path.of("src/test/resources/sample.sql")

  private val tempOut = FunFixture[Path](
    setup = _ => Files.createTempFile("nem12-e2e-test", ".sql"),
    teardown = Files.deleteIfExists(_): Unit
  )

  test("a non-NEM12 header is rejected") {
    assert(validateIsNem12(splitByComma("200,NEM1201009,E1E2,1,E1,N1,01009,kWh,30,20050610")).isLeft)
    assert(validateIsNem12(splitByComma("100,NEM13,200506081149,UNITEDDP,NEMMCO")).isLeft)
    assertEquals(validateIsNem12(splitByComma("100,NEM12,200506081149,UNITEDDP,NEMMCO")), Right(()))
  }

  test("provided sample.csv provides 384 readings") {
    withRows("src/test/resources/sample.csv") { rows =>
      val out = getReadingsFor(rows).toList
      assertEquals(out.collect { case Right(reading) => reading }.flatten.size, 384)
      assertEquals(out.collect { case Left(err) => err }.flatten.size, 0)
    }
  }

  tempOut.test("sample.csv produces the expected sql file") { out =>
    run(sampleFile.toString, out.toString)

    assert(Files.exists(out), "no output file was created")
    assert(Files.exists(out), "output file was empty")
    assertNoDiff(Files.readString(out, UTF_8), Files.readString(expectedFile, UTF_8))
  }

  test("a malformed line is reported but parsing continues") {
    val out = getEmittedSeq(List(valid200, make300Line("20261027"), "550,junk", make300Line("20260628")))

    assertEquals(out.collect { case Left(err) => err }.size, 1)
    assertEquals(out.collect { case Right(reading) => reading }.flatten.size, 96)
  }

  test("a malformed 200 clears context so later 300s are not misattributed") {
    val out = getEmittedSeq(List(valid200, make300Line("20261027"), bad200, make300Line("20260628")))
    val readings = out.collect { case Right(reading) => reading }.flatten

    assertEquals(readings.size, 48)
    assert(readings.forall(_.nmi == "NEM1201009"), "readings were attributed to the wrong NMI")
    assertEquals(out.collect { case Left(err) => err }.size, 2)
  }


