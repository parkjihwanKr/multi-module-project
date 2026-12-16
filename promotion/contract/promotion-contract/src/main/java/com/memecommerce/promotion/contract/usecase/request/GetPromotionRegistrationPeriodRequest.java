package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionRegistrationPeriodRequest {
  private final String sub;
  private final String type;
  private final Instant startAt;
  private final Instant endAt;
  private final ZoneId timeZone;

  @Builder
  private GetPromotionRegistrationPeriodRequest(
      String sub, String type, String startAt, String endAt, String timeZone) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.type = type;
    this.startAt = parseInstant("startAt", startAt);
    this.endAt = parseInstant("endAt", endAt);
    this.timeZone = parseTimeZone(timeZone);
    ValidationAssert.requireNonNull("startAt", this.startAt);
    ValidationAssert.requireNonNull("endAt", this.endAt);
    ValidationAssert.requireTrue(
        this.startAt.isBefore(this.endAt),
        "startAt은 endAt보다 이전이어야 합니다.");
  }

  public static GetPromotionRegistrationPeriodRequest of(
      String sub, String type, String startAt, String endAt, String timeZone) {
    return GetPromotionRegistrationPeriodRequest.builder()
        .sub(sub)
        .type(type)
        .startAt(startAt)
        .endAt(endAt)
        .timeZone(timeZone)
        .build();
  }

  private static ZoneId parseTimeZone(String value) {
    try {
      return ZoneId.of(ValidationAssert.requireNonBlank("timeZone", value));
    } catch (RuntimeException e) {
      throw new IllegalArgumentException("timeZone은 IANA 시간대여야 합니다.", e);
    }
  }

  private static Instant parseInstant(String fieldName, String value) {
    if (value == null || value.isBlank()) return null;

    try {
      return Instant.parse(value);
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException(fieldName + "은 ISO-8601 Instant 형식이어야 합니다.", e);
    }
  }
}
