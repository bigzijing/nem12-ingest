package models

import java.time.{Instant, LocalDateTime}

case class MeterReading(nmi: String, timestamp: LocalDateTime, consumption: BigDecimal)
