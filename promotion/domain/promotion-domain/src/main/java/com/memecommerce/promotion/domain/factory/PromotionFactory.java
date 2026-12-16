package com.memecommerce.promotion.domain.factory;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionImageRef;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class PromotionFactory {

  public Promotion register(
      PromotionTargetType targetType,
      String targetId,
      String targetName,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      String userSub,
      PromotionType type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      Instant now) {
    return register(
        null,
        targetType,
        targetId,
        targetName,
        targetStatus,
        targetSaleStartAt,
        targetSaleEndAt,
        userSub,
        type,
        title,
        description,
        promotionFee,
        startAt,
        endAt,
        null,
        now);
  }

  public Promotion register(
      String id,
      PromotionTargetType targetType,
      String targetId,
      String targetName,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      String userSub,
      PromotionType type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      PromotionImageRef imageRef,
      Instant now) {
    return Promotion.builder()
        .id(id == null || id.isBlank() ? generateId() : id)
        .targetType(targetType)
        .targetId(targetId)
        .targetName(targetName)
        .targetStatus(targetStatus)
        .targetSaleStartAt(targetSaleStartAt)
        .targetSaleEndAt(targetSaleEndAt)
        .userSub(userSub)
        .type(type)
        .status(PromotionStatus.DRAFT_SUBMITTED)
        .imageRef(imageRef)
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

  private String generateId() {
    return UUID.randomUUID().toString();
  }
}
