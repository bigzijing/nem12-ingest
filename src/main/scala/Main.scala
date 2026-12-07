import models.{MeterReading, RecordType, ThreeHundred, TwoHundred}
import utils.Utils.withRows
import writer.SqlFileWriter

import scala.util.Using

type Emitted = Either[String, List[MeterReading]]

private val seed: (Option[TwoHundred], Emitted) = (None, Right(List.empty))

@main def run(input: String, output: String): Unit =

  withRows(input) { rows =>
    Using.resource(new SqlFileWriter(output)) { writer =>
      getReadingsFor(rows).foreach {
        case Left(err) => Console.err.println(err)
        case Right(rs) => writer.writeMeterReadings(rs)
      }
    }
  }

def getReadingsFor(rows: Iterator[List[String]]): Iterator[Emitted] =
  rows
    .scanLeft(seed) {
      case ((twoHundredOpt, _), row) => parseRow(twoHundredOpt, row)
    }
    .drop(1)
    .map(_._2)

private def parseRow(twoHundredOpt: Option[TwoHundred], row: List[String]): (Option[TwoHundred], Emitted) =
  row match
    case Nil => (twoHundredOpt, Left("Empty line"))
    case recInd :: _ =>
      RecordType.fromHeadOfNEMLine(recInd, row)(twoHundredOpt) match
        case Right(record) => process(record, twoHundredOpt)
        case Left(err) =>
          val next = if recInd == "200" then None else twoHundredOpt
          (next, Left(err))

private def process(recordType: RecordType, contextOpt: Option[TwoHundred]): (Option[TwoHundred], Emitted) =
  (recordType, contextOpt) match
    case (t: TwoHundred, _) => (Some(t), Right(List.empty))
    case (t: ThreeHundred, Some(context)) =>
      (contextOpt, Right(t.toMeterReadingWith(context)))
    case _ => (contextOpt, Right(List.empty))
