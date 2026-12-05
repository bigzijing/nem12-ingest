import models.{MeterReading, RecordType, ThreeHundred, TwoHundred}
import utils.Utils.withRows
import writer.ConsoleWriter

@main def hello(file: String): Unit =
  println("Hello world!")
  println(msg)

  val seed: (Option[TwoHundred], Either[String, List[MeterReading]]) = (None, Right(List.empty))

  val res: Iterator[Either[String, List[MeterReading]]] = withRows(file) { rows =>
    rows
      .scanLeft(seed) {
        case ((twoHundredOpt, _), row) =>
          row match
            case Nil => (None, Left("Empty line"))
            case recInd :: _ =>
              RecordType.fromHeadOfNEMLine(recInd, row)(twoHundredOpt) match
                case Right(record) => process(record)(twoHundredOpt)
                case Left(err) => (None, Left(err))

      }
      .drop(1)
      .map(_._2)
  }

  val consoleWriter = new ConsoleWriter

  res
    .foreach {
      case Left(err) => println(err)
      case Right(meterReadings) => consoleWriter.writePostgresStatementsFor(meterReadings)
    }

def msg = "I was compiled by Scala 3. :)"

def process(recordType: RecordType)(context: Option[TwoHundred]): (Option[TwoHundred], Either[String, List[MeterReading]]) =
  recordType match
    case t: TwoHundred => (Some(t), Right(List.empty))
    case t@ThreeHundred(recordIndicator, intervalDate, intervalValues, qualityMethod, reasonCode, reasonDescription, updateDateTime, msatsLoadDateTime) =>
      (context, Right(t.toMeterReadingWith(context.get)))
    case _ => (context, Right(List.empty))