import models.{MeterReading, RecordType, ThreeHundred, TwoHundred}
import utils.Utils.withRows
import writer.SqlFileWriter

import scala.util.Using

type Emitted = Either[String, List[MeterReading]]

private val seed: (Option[TwoHundred], Emitted) = (None, Right(List.empty))

@main def run(input: String, output: String, errorCap: Long = 20): Unit =

  val summary = withRows(input) { rows =>
    Using.resource(new SqlFileWriter(output)) { writer =>
      getReadingsFor(rows).foldLeft(Summary(0L, 0L)) {
        case (acc, Left(err)) =>
          if acc.errors <= errorCap then Console.err.println(err)
          acc.copy(errors = acc.errors + 1)
        case (acc, Right(rs)) =>
          writer.writeMeterReadings(rs)
          acc.copy(readings = acc.readings + rs.size)
      }
    }
  }

  Console.err.println(s"${summary.readings} readings written, ${summary.errors} lines skipped")
  if summary.errors > 0 then sys.exit(1)

def getReadingsFor(rows: Iterator[List[String]]): Iterator[Emitted] =
  rows
    .zip(Iterator.iterate(1L)(_ + 1))
    .scanLeft(seed) {
      case ((twoHundredOpt, _), (row, lineNo)) => parseRow(twoHundredOpt, row, lineNo)
    }
    .drop(1)
    .map(_._2)

private def parseRow(twoHundredOpt: Option[TwoHundred], row: List[String], lineNumber: Long): (Option[TwoHundred], Emitted) =
  row match
    case Nil => (twoHundredOpt, Left(s"Line $lineNumber: Empty line"))
    case recInd :: _ =>
      RecordType.fromHeadOfNEMLine(recInd, row)(twoHundredOpt) match
        case Right(record) => process(record, twoHundredOpt)
        case Left(err) =>
          val next = if recInd == "200" then None else twoHundredOpt
          (next, Left(s"Line $lineNumber: $err"))

private def process(recordType: RecordType, contextOpt: Option[TwoHundred]): (Option[TwoHundred], Emitted) =
  (recordType, contextOpt) match
    case (t: TwoHundred, _) => (Some(t), Right(List.empty))
    case (t: ThreeHundred, Some(context)) =>
      (contextOpt, Right(t.toMeterReadingWith(context)))
    case _ => (contextOpt, Right(List.empty))

final case class Summary(readings: Long, errors: Long)