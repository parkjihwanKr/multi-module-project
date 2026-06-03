package com.memecommerce.promotion.domain.factory;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class PromotionFactory {

  public Promotion register(
      String productId,
      String userSub,
      String type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      Instant now
  ) {
    return Promotion.builder()
        .id(UUID.randomUUID().toString())
        .productId(productId)
        .userSub(userSub)
        .type(PromotionType.from(type))
        .status(PromotionStatus.PAYMENT_PENDING)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }
}
