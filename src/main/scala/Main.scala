import models.{RecordType, TwoHundred, ThreeHundred}
import utils.Utils.withRows

@main def hello(file: String): Unit =
  println("Hello world!")
  println(msg)

  val seed: (Option[TwoHundred], List[Either[String, RecordType]]) = (None, List.empty)

  val res: Iterator[List[Either[String, RecordType]]] = withRows(file) { rows =>
    rows
      .scanLeft(seed) {
        case ((twoHundredOpt, acc), row) =>
          row match
            case Nil => (None, acc appended Left("Empty line"))
            case recInd :: _ =>
              RecordType.fromHeadOfNEMLine(recInd, row)(twoHundredOpt) match
                case Right(record) => process(record)(twoHundredOpt, acc)
                case left => (None, acc appended left)

      }
      .drop(1)
      .map(_._2)
  }

def msg = "I was compiled by Scala 3. :)"

def process(recordType: RecordType)(context: Option[TwoHundred], acc: List[Either[String, RecordType]]): (Option[TwoHundred], List[Either[String, RecordType]]) =
  recordType match
    case t: TwoHundred => (Some(t), acc)
    case t@ThreeHundred(recordIndicator, intervalDate, intervalValues, qualityMethod, reasonCode, reasonDescription, updateDateTime, msatsLoadDateTime) => (context, acc appended Right(t))
    case _ => (context, acc)