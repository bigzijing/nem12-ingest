import models.{MeterReading, RecordType, ThreeHundred, TwoHundred}
import utils.Utils.withRows
import writer.{ConsoleWriter, SqlFileWriter}

import scala.util.Using

@main def hello(input: String, output: String): Unit =
  val seed: (Option[TwoHundred], Either[String, List[MeterReading]]) = (None, Right(List.empty))

  withRows(input) { rows =>
    val res: Iterator[Either[String, List[MeterReading]]] = rows
      .scanLeft(seed) {
        case ((twoHundredOpt, _), row) =>
          row match
            case Nil => (twoHundredOpt, Left("Empty line"))
            case recInd :: _ =>
              RecordType.fromHeadOfNEMLine(recInd, row)(twoHundredOpt) match
                case Right(record) => process(record)(twoHundredOpt)
                case Left(err) =>
                  val next = if recInd == "200" then None else twoHundredOpt
                  (next, Left(err))

      }
      .drop(1)
      .map(_._2)


    Using.resource(new SqlFileWriter(output)) { w =>
      res
        .foreach {
          case Left(err) => println(err)
          case Right(meterReadings) => w.writeMeterReadings(meterReadings)
        }
    }
  }

def process(recordType: RecordType)(contextOpt: Option[TwoHundred]): (Option[TwoHundred], Either[String, List[MeterReading]]) =
  (recordType, contextOpt) match
    case (t: TwoHundred, _) => (Some(t), Right(List.empty))
    case (t: ThreeHundred, Some(context)) =>
      (contextOpt, Right(t.toMeterReadingWith(context)))
    case _ => (contextOpt, Right(List.empty))