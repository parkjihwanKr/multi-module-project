package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.promotion.domain.entity.Promotion;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPromotionSummaryResponse {
  private final String id;
  private final String productId;
  private final String targetType;
  private final String targetId;
  private final String userSub;
  private final String type;
  private final String status;
  private final String title;
  private final String description;
  private final String promotionFee;
  private final String startAt;
  private final String endAt;
  private final String createdAt;
  private final String updatedAt;

  public static GetPromotionSummaryResponse from(Promotion promotion) {
    return GetPromotionSummaryResponse.builder()
        .id(promotion.getId())
        .productId(promotion.getProductId())
        .targetType(promotion.getTargetType().getCode())
        .targetId(promotion.getTargetId())
        .userSub(promotion.getUserSub())
        .type(promotion.getType().getCode())
        .status(PromotionResponseSupport.statusCode(promotion.getStatus()))
        .title(promotion.getTitle())
        .description(promotion.getDescription())
        .promotionFee(PromotionResponseSupport.decimal(promotion.getPromotionFee()))
        .startAt(PromotionResponseSupport.isoInstant(promotion.getStartAt()))
        .endAt(PromotionResponseSupport.isoInstant(promotion.getEndAt()))
        .createdAt(PromotionResponseSupport.isoInstant(promotion.getCreatedAt()))
        .updatedAt(PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()))
        .build();
  }
}
