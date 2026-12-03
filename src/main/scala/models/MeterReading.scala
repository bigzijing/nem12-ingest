package models

import java.time.Instant
import java.util.UUID

case class MeterReading(uuid: UUID, nmi: String, timestamp: Instant, consumption: Int)
