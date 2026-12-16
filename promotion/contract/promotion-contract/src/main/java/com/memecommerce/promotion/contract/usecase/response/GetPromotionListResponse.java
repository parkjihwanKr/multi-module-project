package com.memecommerce.promotion.contract.usecase.response;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetPromotionListResponse {
  private final int size;
  private final List<Item> promotions;

  public static GetPromotionListResponse of(List<Item> promotions) {
    List<Item> normalizedPromotions =
        promotions == null
            ? Collections.emptyList()
            : promotions.stream()
                .limit(10)
                .toList();

    return GetPromotionListResponse.builder()
        .size(normalizedPromotions.size())
        .promotions(normalizedPromotions)
        .build();
  }

  @Getter
  @Builder
  public static class Item {
    private final String id;
    private final String targetType;
    private final String targetId;
    private final String targetName;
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

    public static Item of(
        String id,
        String targetType,
        String targetId,
        String targetName,
        String userSub,
        String type,
        String status,
        String previousStatus,
        String cancelReason,
        String title,
        String description,
        String promotionFee,
        String startAt,
        String endAt,
        String createdAt,
        String updatedAt) {
      return Item.builder()
          .id(id)
          .targetType(targetType)
          .targetId(targetId)
          .targetName(targetName)
          .userSub(userSub)
          .type(type)
          .status(status)
          .previousStatus(previousStatus)
          .cancelReason(cancelReason)
          .title(title)
          .description(description)
          .promotionFee(promotionFee)
          .startAt(startAt)
          .endAt(endAt)
          .createdAt(createdAt)
          .updatedAt(updatedAt)
          .build();
    }
  }
}
