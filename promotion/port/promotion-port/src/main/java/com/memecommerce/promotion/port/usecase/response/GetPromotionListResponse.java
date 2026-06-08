package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.promotion.domain.entity.Promotion;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPromotionListResponse {
  private final int size;
  private final List<Item> promotions;

  public static GetPromotionListResponse from(List<Promotion> promotions) {
    List<Item> items =
        promotions == null
            ? List.of()
            : promotions.stream()
                .limit(10)
                .map(Item::from)
                .toList();

    return GetPromotionListResponse.builder()
        .size(items.size())
        .promotions(items)
        .build();
  }

  @Getter
  @Builder
  public static class Item {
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

    public static Item from(Promotion promotion) {
      return Item.builder()
          .id(promotion.getId())
          .productId(promotion.getProductId())
          .targetType(promotion.getTargetType().getCode())
          .targetId(promotion.getTargetId())
          .userSub(promotion.getUserSub())
          .type(promotion.getType().getCode())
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
          .build();
    }
  }
}
