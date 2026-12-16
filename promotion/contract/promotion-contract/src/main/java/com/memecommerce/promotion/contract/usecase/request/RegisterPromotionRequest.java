package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionRequest {
  private final Long salesLimit;
  private final BigDecimal timeSaleUnitPrice;

  private final java.util.List<com.memecommerce.promotion.domain.entity.TimeSaleStockAllocation> stockAllocations;
  private final String sub;
  private final String role;
  private final String targetType;      // promotionTargetType
  private final String targetId;
  private final String targetName;
  private final String targetStatus;
  private final Instant targetSaleStartAt;
  private final Instant targetSaleEndAt;
  private final String type;            // promotionType
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;
  private final ZoneId timeZone;

  @Builder
  private RegisterPromotionRequest(
      String sub,
      String role,
      String targetType,
      String targetId,
      String targetName,
      String targetStatus,
      String targetSaleStartAt,
      String targetSaleEndAt,
      String type,
      String title,
      String description,
      String promotionFee,
      String startAt,
      String endAt,
      String timeZone,
      java.util.List<com.memecommerce.promotion.domain.entity.TimeSaleStockAllocation> stockAllocations,
      String salesLimit, String timeSaleUnitPrice
  ) {
    if (salesLimit != null && !salesLimit.matches("[1-9][0-9]{0,8}"))
      throw new IllegalArgumentException("판매 한도는 1~999999999 정수여야 합니다.");
    if (timeSaleUnitPrice != null && !timeSaleUnitPrice.matches("[1-9][0-9]{0,11}"))
      throw new IllegalArgumentException("타임세일 판매가는 양의 원 단위 정수여야 합니다.");
    this.timeSaleUnitPrice = timeSaleUnitPrice == null ? null : new BigDecimal(timeSaleUnitPrice);
    this.salesLimit = salesLimit == null ? null : Long.valueOf(salesLimit);
    this.stockAllocations = stockAllocations == null ? java.util.List.of() : java.util.List.copyOf(stockAllocations);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = ValidationAssert.requireNonBlank("role", role);
    this.targetType = targetType;
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.targetName = ValidationAssert.requireNonBlank("targetName", targetName);
    this.targetStatus = validateTargetStatus(targetStatus);
    this.targetSaleStartAt = parseInstant("targetSaleStartAt", targetSaleStartAt);
    this.targetSaleEndAt = parseInstant("targetSaleEndAt", targetSaleEndAt);
    this.type = type;
    ContentTextAssert.requireTitle("제목", title);
    this.title = ValidationAssert.trimToNull(title);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.trimToNull(description);
    this.promotionFee = parseBigDecimal("promotionFee", promotionFee);
    this.startAt = parseInstant("startAt", startAt);
    this.endAt = parseInstant("endAt", endAt);
    this.timeZone = parseTimeZone(timeZone);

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
      String role,
      String targetType,
      String targetId,
      String targetName,
      String targetStatus,
      String targetSaleStartAt,
      String targetSaleEndAt,
      String type,
      String title,
      String description,
      String promotionFee,
      String startAt,
      String endAt,
      String timeZone
  ) {
    return RegisterPromotionRequest.builder()
        .sub(sub)
        .role(role)
        .targetType(targetType)
        .targetId(targetId)
        .targetName(targetName)
        .targetStatus(targetStatus)
        .targetSaleStartAt(targetSaleStartAt)
        .targetSaleEndAt(targetSaleEndAt)
        .type(type)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .timeZone(timeZone)
        .build();
  }

  private static String validateTargetStatus(String targetStatus) {
    String normalized = ValidationAssert.requireNonBlank("targetStatus", targetStatus).trim();
    ValidationAssert.requireTrue(
        Set.of("ON_SALE", "COMING_SOON").contains(normalized),
        "targetStatus는 ON_SALE 또는 COMING_SOON만 사용할 수 있습니다.");
    return normalized;
  }

  private static Instant parseInstant(String fieldName, String value) {
    try {
      return Instant.parse(ValidationAssert.requireNonBlank(fieldName, value).trim());
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException(fieldName + "은 ISO-8601 Instant 형식이어야 합니다.", e);
    }
  }

  private static BigDecimal parseBigDecimal(String fieldName, String value) {
    try {
      return new BigDecimal(ValidationAssert.requireNonBlank(fieldName, value).trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(fieldName + "은 숫자 형식이어야 합니다.", e);
    }
  }

  private static ZoneId parseTimeZone(String value) {
    try {
      return ZoneId.of(ValidationAssert.requireNonBlank("timeZone", value).trim());
    } catch (RuntimeException e) {
      throw new IllegalArgumentException("timeZone은 IANA 시간대여야 합니다.", e);
    }
  }

}
