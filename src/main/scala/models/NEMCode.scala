package models

import java.time.LocalDateTime

sealed trait RecordType

case class OneHundred(recordIndicator: Int, versionHeader: String, dateTime: LocalDateTime, fromParticipant: String, toParticipant: String) extends RecordType

case class TwoHundred(recordIndicator: Int, nmi: String, nmiConfiguration: String, registerId: Option[String], nmiSuffix: String, mdmDataStreamingIdentifier: Option[String], meterSerialNumber: Option[String], uom: String, intervalLength: Int, nextScheduledReadDate: LocalDateTime) extends RecordType

case class ThreeHundred(recordIndicator: Int, intervalDate: LocalDateTime, intervalValues: List[Int], qualityMethod: String, reasonCode: Option[String], reasonDescription: Option[String], updateDateTime: Option[LocalDateTime], msatsLoadDateTime: LocalDateTime) extends RecordType

case class FourHundred(recordIndicator: Int, startInterval: Int, endInterval: Int, qualityMethod: String, resaonCode: Option[Int], reasonDescription: Option[String]) extends RecordType

case class FiveHundred(recordIndicator: Int, transCode: Char, retServiceOrder: Option[String], readDateTime: Option[LocalDateTime], indexRead: Option[String]) extends RecordType

case object NineHundred extends RecordType
