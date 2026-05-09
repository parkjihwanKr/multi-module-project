package com.memecommerce.promotion.port.usecase.response;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPromotionListResponse {
  private final int size;
  private final List<Item> promotions;

  public static GetPromotionListResponse from(List<Promotion> promotions) {
    List<Item> items = promotions == null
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
    private final String userSub;
    private final String type;
    private final String status;
    private final String previousStatus;
    private final PromotionCancelReason cancelReason;
    private final String title;
    private final String description;
    private final BigDecimal promotionFee;
    private final Instant startAt;
    private final Instant endAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    public static Item from(Promotion promotion) {
      return Item.builder()
          .id(promotion.getId())
          .productId(promotion.getProductId())
          .userSub(promotion.getUserSub())
          .type(promotion.getType())
          .status(promotion.getStatus() == null ? null : promotion.getStatus().getCode())
          .previousStatus(
              promotion.getPreviousStatus() == null ? null : promotion.getPreviousStatus().getCode())
          .cancelReason(promotion.getCancelReason())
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
}
