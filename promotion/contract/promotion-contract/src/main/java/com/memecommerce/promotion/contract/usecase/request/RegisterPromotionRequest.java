package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionRequest {

  private final String sub;
  private final String targetType;      // promotionTargetType
  private final String targetId;
  private final String type;            // promotionType
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;

  @Builder
  private RegisterPromotionRequest(
      String sub,
      String targetType,
      String targetId,
      String type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt
  ) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.targetType = targetType;
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.type = type;
    this.title = ValidationAssert.trimToNull(title);
    this.description = ValidationAssert.trimToNull(description);
    this.promotionFee = ValidationAssert.requireNonNull("promotionFee", promotionFee);
    this.startAt = ValidationAssert.requireNonNull("startAt", startAt);
    this.endAt = ValidationAssert.requireNonNull("endAt", endAt);

    ValidationAssert.requireTrue(
        this.promotionFee.signum() >= 0,
        "promotionFee는 0 이상이어야 합니다.");
    ValidationAssert.requireTrue(
        this.startAt.isBefore(this.endAt),
        "startAt은 endAt보다 이전이어야 합니다.");
  }

  public static RegisterPromotionRequest of(
      String sub,
      String targetType,
      String targetId,
      String type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt
  ) {
    return RegisterPromotionRequest.builder()
        .sub(sub)
        .targetType(targetType)
        .targetId(targetId)
        .type(type)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .build();
  }
}
