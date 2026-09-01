package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionRequest {

  private final String sub;
  private final String targetType;      // promotionTargetType
  private final String targetId;
  private final String targetStatus;
  private final Instant targetSaleStartAt;
  private final Instant targetSaleEndAt;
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
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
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
    this.targetStatus = validateTargetStatus(targetStatus);
    this.targetSaleStartAt = ValidationAssert.requireNonNull("targetSaleStartAt", targetSaleStartAt);
    this.targetSaleEndAt = ValidationAssert.requireNonNull("targetSaleEndAt", targetSaleEndAt);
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
    ValidationAssert.requireTrue(
        this.targetSaleStartAt.isBefore(this.targetSaleEndAt),
        "targetSaleStartAt은 targetSaleEndAt보다 이전이어야 합니다.");
    ValidationAssert.requireTrue(
        !this.startAt.isBefore(this.targetSaleStartAt),
        "프로모션 시작 일시는 대상 상품 판매 시작 일시보다 빠를 수 없습니다.");
    ValidationAssert.requireTrue(
        !this.endAt.isAfter(this.targetSaleEndAt),
        "프로모션 종료 일시는 대상 상품 판매 종료 일시보다 늦을 수 없습니다.");
  }

  public static RegisterPromotionRequest of(
      String sub,
      String targetType,
      String targetId,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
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
        .targetStatus(targetStatus)
        .targetSaleStartAt(targetSaleStartAt)
        .targetSaleEndAt(targetSaleEndAt)
        .type(type)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .build();
  }

  private static String validateTargetStatus(String targetStatus) {
    String normalized = ValidationAssert.requireNonBlank("targetStatus", targetStatus).trim();
    ValidationAssert.requireTrue(
        Set.of("ON_SALE", "COMING_SOON").contains(normalized),
        "targetStatus는 ON_SALE 또는 COMING_SOON만 사용할 수 있습니다.");
    return normalized;
  }
}
