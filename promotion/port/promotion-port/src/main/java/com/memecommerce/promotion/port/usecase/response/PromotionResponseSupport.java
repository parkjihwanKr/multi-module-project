package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

final class PromotionResponseSupport {
  private PromotionResponseSupport() {}

  static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }

  static String statusCode(PromotionStatus status) {
    return status == null ? null : status.getCode();
  }

  static String cancelReasonCode(PromotionCancelReason cancelReason) {
    return cancelReason == null ? null : cancelReason.getCode();
  }
}
