import munit.FunSuite
import utils.Utils.withRows

import java.nio.file.{Files, Path}
import java.nio.charset.StandardCharsets.UTF_8

class LargeFileSuite extends FunSuite:

  private val records = 1_000_000
  private val totalReadings = records * 48

  private val bigFile = FunFixture[Path](
    setup = _ =>
      val p = Files.createTempFile("nem12-large", ".csv")
      val w = Files.newBufferedWriter(p, UTF_8)
      try
        w.write("100,NEM12,200506081149,UNITEDDP,NEMMCO\n")
        w.write("200,NEM1201009,E1E2,1,E1,N1,01009,kWh,30,20050610\n")
        val values = (1 to 48).map(i => f"0.$i%03d").mkString(",")
        for _ <- 0 until records do
          w.write(s"300,20050301,$values,A,,,20050310121004,20050310182204\n")
        w.write("900\n")
      finally w.close()
      p,
    teardown = Files.deleteIfExists(_): Unit
  )

  bigFile.test("a file far larger than the heap is processed without accumulating") { input =>
    val counted = withRows(input.toString) { rows =>
      getReadingsFor(rows).foldLeft(0L) {
        case (n, Right(rs)) => n + rs.size
        case (_, Left(err)) => fail(s"unexpected error: $err")
      }
    }
    assertEquals(counted, totalReadings.toLong)
  }
