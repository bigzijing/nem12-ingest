package models

import utils.Utils.{parseStringToOption, toOptionalEither}

import java.time.{LocalDate, LocalDateTime}
import java.time.format.DateTimeFormatter
import scala.util.Try

sealed trait RecordType

case class OneHundred(versionHeader: String, dateTime: LocalDateTime, fromParticipant: String, toParticipant: String) extends RecordType

case class TwoHundred(nmi: String, nmiConfiguration: String, registerId: Option[String], nmiSuffix: String, mdmDataStreamingIdentifier: Option[String], meterSerialNumber: Option[String], uom: String, intervalLength: Int, nextScheduledReadDate: Option[LocalDate]) extends RecordType

case class ThreeHundred(intervalDate: LocalDate, intervalValues: List[BigDecimal], qualityMethod: String, reasonCode: Option[Int], reasonDescription: Option[String], updateDateTime: Option[LocalDateTime], msatsLoadDateTime: Option[LocalDateTime]) extends RecordType {
  def toMeterReadingWith(twoHundred: TwoHundred): List[MeterReading] =
    val start = intervalDate.atStartOfDay()
    intervalValues.zipWithIndex.map {
      case (intVal, in) => MeterReading(twoHundred.nmi, start.plusMinutes((in + 1) * twoHundred.intervalLength), intVal)
    }
}

case class FourHundred(startInterval: Int, endInterval: Int, qualityMethod: String, reasonCode: Option[Int], reasonDescription: Option[String]) extends RecordType

case class FiveHundred(transCode: Char, retServiceOrder: Option[String], readDateTime: Option[LocalDateTime], indexRead: Option[String]) extends RecordType

case object NineHundred extends RecordType


object RecordType:

  private val yyyyMMddHHmm = DateTimeFormatter.ofPattern("yyyyMMddHHmm")
  private val yyyyMMddHHmmss = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
  private val yyyyMMdd = DateTimeFormatter.BASIC_ISO_DATE

  val MINS_IN_A_DAY = 1440

  private val validIntervals = Set(5, 15, 30)
  private val validTransCodes = Set('A', 'C', 'G', 'D', 'E', 'N', 'O', 'S', 'R')

  def fromHeadOfNEMLine(recordInd: String, row: List[String])(twoHundredOpt: Option[TwoHundred]): Either[String, RecordType] = recordInd match
    case "100" => oneHundred(row)
    case "200" => twoHundred(row)
    case "300" => twoHundredOpt match
      case Some(twoHundred) => threeHundred(row)(twoHundred)
      case _ => Left("300 record without a previous 200")
    case "400" => fourHundred(row)
    case "500" => fiveHundred(row)
    case "900" if row.tail.isEmpty => Right(NineHundred)
    case "900" => Left("900 record should not have any trailing fields")
    case _ => Left("Invalid Record Indicator")

  private def oneHundred(line: List[String]): Either[String, OneHundred] = line match
    case List(_, verHeadRaw, dateTimeRaw, fromPRaw, toPRaw) =>
      for
        dateTime <- Try(LocalDateTime.parse(dateTimeRaw, yyyyMMddHHmm)).toOption.toRight(s"100 DateTime not a valid date time: $dateTimeRaw")
      yield OneHundred(verHeadRaw, dateTime, fromPRaw, toPRaw)
    case _ => Left("100 Record malformed")

  private def twoHundred(line: List[String]): Either[String, TwoHundred] = line match
    case List(_, nmi, nmiConfig, regIdRaw, nmiSuffix, mdmDataStreamingIdRaw, meterSNRaw, uom, intervalLengthRaw, nextSchedReadDateRaw) =>
      for
        intervalLen <- intervalLengthRaw.toIntOption.toRight(s"200 Interval Length not a valid number: $intervalLengthRaw")
        intervalLength <- if validIntervals.contains(intervalLen) then Right(intervalLen) else Left(s"200 Interval Length not a valid interval length: $intervalLen")
        nextSchedRead <- toOptionalEither[String, String, LocalDate](parseStringToOption(nextSchedReadDateRaw))(str => Try(LocalDate.parse(str, yyyyMMdd)).toOption.toRight(s"200 NextScheduledReadDate not a valid date: $nextSchedReadDateRaw"))
      yield TwoHundred(nmi, nmiConfig, parseStringToOption(regIdRaw), nmiSuffix, parseStringToOption(mdmDataStreamingIdRaw), parseStringToOption(meterSNRaw), uom, intervalLength, nextSchedRead)
    case _ => Left("200 Record malformed")

  private def threeHundred(line: List[String])(twoHundred: TwoHundred): Either[String, ThreeHundred] =
    val intervals = MINS_IN_A_DAY / twoHundred.intervalLength

    if line.size == 7 + intervals then
      val (head, rest) = line.splitAt(2)
      val (mid, tail) = rest.splitAt(rest.length - 5)

      (head, tail) match
        case (List(_, intervalDateRaw), List(qualityMethod, reasonCodeRaw, reasonDescRaw, updateDateTimeRaw, msatsLoadDateTimeRaw)) =>
          for
            parsed <- Try(mid.map(BigDecimal(_))).toOption.toRight("300 Interval Values not valid numbers")
            intervalValues <- Either.cond(parsed.forall(_ >= 0), parsed, "300 Interval Values must not be negative")
            intervalDate <- Try(LocalDate.parse(intervalDateRaw, yyyyMMdd)).toOption.toRight(s"300 Interval Date not a valid Date: $intervalDateRaw")
            updateDateTimeOpt <- toOptionalEither[String, String, LocalDateTime](parseStringToOption(updateDateTimeRaw))(str => Try(LocalDateTime.parse(str, yyyyMMddHHmmss)).toOption.toRight(s"300 Update Date Time not a valid Date Time: $updateDateTimeRaw"))
            msatsLoadDateTimeOpt <- toOptionalEither[String, String, LocalDateTime](parseStringToOption(msatsLoadDateTimeRaw))(str => Try(LocalDateTime.parse(str, yyyyMMddHHmmss)).toOption.toRight(s"300 MSATS Load Date Time not a valid Date Time: $msatsLoadDateTimeRaw"))
            reasonCodeOpt <- toOptionalEither[String, String, Int](parseStringToOption(reasonCodeRaw))(_.toIntOption.toRight(s"300 Reason Code supplied but not a valid number: $reasonCodeRaw"))
          yield ThreeHundred(intervalDate, intervalValues, qualityMethod, reasonCodeOpt, parseStringToOption(reasonDescRaw), updateDateTimeOpt, msatsLoadDateTimeOpt)
        case _ => Left("300 Record malformed")
    else Left("300 Record malformed (not enough comma-separated values)")

  private def fourHundred(line: List[String]): Either[String, FourHundred] = line match
    case List(_, startingIntRaw, endIntRaw, qualityMethod, reasonCodeRaw, reasonDescRaw) =>
      for
        startInt <- startingIntRaw.toIntOption.toRight("400 Starting Interval not a valid number")
        endInt <- endIntRaw.toIntOption.toRight("400 End Interval not a valid number")
        reasonCodeOpt <- toOptionalEither[String, String, Int](parseStringToOption(reasonCodeRaw))(_.toIntOption.toRight(s"400 Reason Code supplied but not a valid number: $reasonCodeRaw"))
      yield FourHundred(startInt, endInt, qualityMethod, reasonCodeOpt, parseStringToOption(reasonDescRaw))
    case _ => Left("400 Record malformed")

  private def fiveHundred(line: List[String]): Either[String, FiveHundred] = line match
    case List(_, transCodeRaw, retServiceOrderRaw, readDateTimeRaw, inReadRaw) =>
      for {
        transC <- Option.when[Char](transCodeRaw.length == 1)(transCodeRaw.head).filter(validTransCodes.contains).toRight(s"500 TransCode not a valid transaction code: $transCodeRaw")
        readDateTime <- toOptionalEither[String, String, LocalDateTime](parseStringToOption(readDateTimeRaw))(str => Try(LocalDateTime.parse(str, yyyyMMddHHmmss)).toOption.toRight(s"500 ReadDateTime not a valid DateTime: $readDateTimeRaw"))
      } yield FiveHundred(transC, parseStringToOption(retServiceOrderRaw), readDateTime, parseStringToOption(inReadRaw))
    case _ => Left("500 Record malformed")
