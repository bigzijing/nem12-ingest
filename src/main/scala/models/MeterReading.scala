package models

import java.time.LocalDateTime

case class MeterReading(nmi: String, timestamp: LocalDateTime, consumption: BigDecimal)
