package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchPromotionRequest {

  private final String sub;
  private final String id;
  private final String status;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;

  @Builder
  private PatchPromotionRequest(
      String sub,
      String id,
      String status,
      String title,
      String description,
      String promotionFee,
      String startAt,
      String endAt
  ) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.status = validatePatchStatus(status);
    ContentTextAssert.requireTitle("제목", title);
    this.title = ValidationAssert.trimToNull(title);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.trimToNull(description);
    this.promotionFee = parseBigDecimal("promotionFee", promotionFee);
    this.startAt = parseInstant("startAt", startAt);
    this.endAt = parseInstant("endAt", endAt);

    ValidationAssert.requireTrue(hasPatchField(), "수정할 프로모션 필드가 필요합니다.");
    if (this.promotionFee != null) {
      ValidationAssert.requireTrue(
          this.promotionFee.signum() >= 0,
          "promotionFee는 0 이상이어야 합니다.");
    }
    if (this.startAt != null && this.endAt != null) {
      ValidationAssert.requireTrue(
          this.startAt.isBefore(this.endAt),
          "startAt은 endAt보다 이전이어야 합니다.");
    }
  }

  public static PatchPromotionRequest of(
      String sub,
      String id,
      String status,
      String title,
      String description,
      String promotionFee,
      String startAt,
      String endAt
  ) {
    return PatchPromotionRequest.builder()
        .sub(sub)
        .id(id)
        .status(status)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .build();
  }

  private boolean hasPatchField() {
    return title != null
        || description != null
        || promotionFee != null
        || startAt != null
        || endAt != null;
  }

  private static String validatePatchStatus(String status) {
    String normalized = ValidationAssert.requireNonBlank("status", status).trim().toUpperCase();
    if (!Set.of(
        "DRAFT_SUBMITTED",
        "DRAFT_REJECTED",
        "FINALS_REQUESTER_REJECTED",
        "FINALS_ADMIN_REJECTED").contains(normalized)) {
      throw new IllegalArgumentException(
          "status는 DRAFT_SUBMITTED, DRAFT_REJECTED, FINALS_REQUESTER_REJECTED 또는 "
              + "FINALS_ADMIN_REJECTED여야 합니다.");
    }
    return normalized;
  }

  private static Instant parseInstant(String fieldName, String value) {
    if (value == null || value.isBlank()) return null;
    try {
      return Instant.parse(value.trim());
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException(fieldName + "은 ISO-8601 Instant 형식이어야 합니다.", e);
    }
  }

  private static BigDecimal parseBigDecimal(String fieldName, String value) {
    if (value == null || value.isBlank()) return null;
    try {
      return new BigDecimal(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(fieldName + "은 숫자 형식이어야 합니다.", e);
    }
  }
}
