package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.promotion.domain.entity.Promotion;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RegisterPromotionResponse {
  private final String id;
  private final String productId;
  private final String userSub;
  private final String type;
  private final String status;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;
  private final Instant createdAt;
  private final Instant updatedAt;

  public static RegisterPromotionResponse from(Promotion promotion) {
    return RegisterPromotionResponse.builder()
        .id(promotion.getId())
        .productId(promotion.getProductId())
        .userSub(promotion.getUserSub())
        .type(promotion.getType())
        .status(promotion.getStatus() == null ? null : promotion.getStatus().getCode())
        .title(promotion.getTitle())
        .description(promotion.getDescription())
        .promotionFee(promotion.getPromotionFee())
        .startAt(promotion.getStartAt())
        .endAt(promotion.getEndAt())
        .createdAt(promotion.getCreatedAt())
        .updatedAt(promotion.getUpdatedAt())
        .build();
  }
}
