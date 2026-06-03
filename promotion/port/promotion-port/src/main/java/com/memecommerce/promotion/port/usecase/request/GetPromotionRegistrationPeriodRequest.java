package com.memecommerce.promotion.port.usecase.request;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionRegistrationPeriodRequest {
  private final String sub;
  private final PromotionType type;
  private final Instant startAt;
  private final Instant endAt;

  @Builder
  private GetPromotionRegistrationPeriodRequest(String sub, String type, String startAt, String endAt) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.type = PromotionType.from(type);
    this.startAt = parseInstant("startAt", startAt);
    this.endAt = parseInstant("endAt", endAt);
    ValidationAssert.requireNonNull("startAt", this.startAt);
    ValidationAssert.requireNonNull("endAt", this.endAt);
    ValidationAssert.requireTrue(
        this.startAt.isBefore(this.endAt),
        "startAt은 endAt보다 이전이어야 합니다.");
  }

  public static GetPromotionRegistrationPeriodRequest of(
      String sub, String type, String startAt, String endAt) {
    return GetPromotionRegistrationPeriodRequest.builder()
        .sub(sub)
        .type(type)
        .startAt(startAt)
        .endAt(endAt)
        .build();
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
