package models

import java.time.{Instant, LocalDateTime}
import java.util.UUID

case class MeterReading(uuid: UUID, nmi: String, timestamp: LocalDateTime, consumption: BigDecimal)
