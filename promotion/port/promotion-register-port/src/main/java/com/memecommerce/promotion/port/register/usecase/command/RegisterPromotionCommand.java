package com.memecommerce.promotion.port.register.usecase.command;

import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionCommand {

  private final String sub;
  private final PromotionTargetType targetType;
  private final String targetId;
  private final String targetStatus;
  private final Instant targetSaleStartAt;
  private final Instant targetSaleEndAt;
  private final PromotionType type;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;

  @Builder
  private RegisterPromotionCommand(
      String sub,
      PromotionTargetType targetType,
      String targetId,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      PromotionType type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt
  ) {
    this.sub = sub;
    this.targetType = targetType;
    this.targetId = targetId;
    this.targetStatus = targetStatus;
    this.targetSaleStartAt = targetSaleStartAt;
    this.targetSaleEndAt = targetSaleEndAt;
    this.type = type;
    this.title = title;
    this.description = description;
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
  }

  public static RegisterPromotionCommand of(
      String sub,
      PromotionTargetType targetType,
      String targetId,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      PromotionType type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt
  ) {
    return RegisterPromotionCommand.builder()
        .sub(sub)
        .targetType(targetType)
        .targetId(targetId)
        .targetStatus(targetStatus)
        .targetSaleStartAt(targetSaleStartAt)
        .targetSaleEndAt(targetSaleEndAt)
        .type(type)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .build();
  }
}
