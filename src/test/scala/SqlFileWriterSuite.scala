import munit.FunSuite

import java.nio.file.{Files, Path}

class SqlFileWriterSuite extends FunSuite:
  val tmpFile = FunFixture[Path](
    setup = _ => Files.createTempFile("nem12", ".sql"),
    teardown = Files.deleteIfExists(_): Unit
  )


