import munit.FunSuite
import utils.Utils.withRows

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.{Files, Path}

class MainSuite extends FunSuite:

  private val sampleFile = Path.of("src/test/resources/sample.csv")
  private val expectedFile = Path.of("src/test/resources/sample.sql")

  private val tempOut = FunFixture[Path](
    setup = _ => Files.createTempFile("nem12-e2e-test", ".sql"),
    teardown = Files.deleteIfExists
  )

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


