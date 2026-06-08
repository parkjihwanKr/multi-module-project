package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.promotion.domain.entity.Promotion;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetMyPromotionResponse {
  private final String id;
  private final String productId;
  private final String targetType;
  private final String targetId;
  private final String userSub;
  private final String type;
  private final String status;
  private final String previousStatus;
  private final String cancelReason;
  private final String title;
  private final String description;
  private final String promotionFee;
  private final String startAt;
  private final String endAt;
  private final String createdAt;
  private final String updatedAt;
  private final String deletedAt;

  public static GetMyPromotionResponse from(Promotion promotion) {
    return GetMyPromotionResponse.builder()
        .id(promotion.getId())
        .productId(promotion.getProductId())
        .targetType(promotion.getTargetType().getCode())
        .targetId(promotion.getTargetId())
        .userSub(promotion.getUserSub())
        .type(promotion.getType() == null ? null : promotion.getType().name())
        .status(PromotionResponseSupport.statusCode(promotion.getStatus()))
        .previousStatus(PromotionResponseSupport.statusCode(promotion.getPreviousStatus()))
        .cancelReason(PromotionResponseSupport.cancelReasonCode(promotion.getCancelReason()))
        .title(promotion.getTitle())
        .description(promotion.getDescription())
        .promotionFee(PromotionResponseSupport.decimal(promotion.getPromotionFee()))
        .startAt(PromotionResponseSupport.isoInstant(promotion.getStartAt()))
        .endAt(PromotionResponseSupport.isoInstant(promotion.getEndAt()))
        .createdAt(PromotionResponseSupport.isoInstant(promotion.getCreatedAt()))
        .updatedAt(PromotionResponseSupport.isoInstant(promotion.getUpdatedAt()))
        .deletedAt(PromotionResponseSupport.isoInstant(promotion.getDeletedAt()))
        .build();
  }
}
