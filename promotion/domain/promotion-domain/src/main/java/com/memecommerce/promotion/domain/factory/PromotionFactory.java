package com.memecommerce.promotion.domain.factory;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class PromotionFactory {

  public Promotion register(
      PromotionTargetType targetType,
      String targetId,
      String userSub,
      PromotionType type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      Instant now
  ) {
    return Promotion.builder()
        .id(generateId())
        .productId(PromotionTargetType.PRODUCT.equals(targetType) ? targetId : null)
        .targetType(targetType)
        .targetId(targetId)
        .userSub(userSub)
        .type(type)
        .status(PromotionStatus.DRAFT_SUBMITTED)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .beforePromotionViewCount(0L)
        .beforePromotionOrderCount(0L)
        .afterPromotionViewCount(null)
        .afterPromotionOrderCount(null)
        .startAt(startAt)
        .endAt(endAt)
        .createdAt(now)
        .updatedAt(now)
//        .deletedAt(null)
//        .cancelReason(null)
//        .previousStatus(null)
        .build();
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
