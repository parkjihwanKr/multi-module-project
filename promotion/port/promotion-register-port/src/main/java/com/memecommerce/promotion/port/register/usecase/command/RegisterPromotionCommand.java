package com.memecommerce.promotion.port.register.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionCommand {

  private final com.memecommerce.promotion.domain.entity.TimeSaleDetails timeSaleDetails;
  private final String sub;
  private final PromotionTargetType targetType;
  private final String targetId;
  private final String targetName;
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
      String targetName,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      PromotionType type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      com.memecommerce.promotion.domain.entity.TimeSaleDetails timeSaleDetails) {
    this.timeSaleDetails =
        timeSaleDetails == null
            ? com.memecommerce.promotion.domain.entity.TimeSaleDetails.none()
            : timeSaleDetails;
    this.sub = sub;
    this.targetType = targetType;
    this.targetId = targetId;
    this.targetName = targetName;
    this.targetStatus = targetStatus;
    this.targetSaleStartAt = targetSaleStartAt;
    this.targetSaleEndAt = targetSaleEndAt;
    this.type = type;
    ContentTextAssert.requireTitle("제목", title);
    this.title = title;
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
  }

  public RegisterPromotionCommand withTimeSaleDetails(
      com.memecommerce.promotion.domain.entity.TimeSaleDetails details) {
    return builder()
        .sub(sub)
        .targetType(targetType)
        .targetId(targetId)
        .targetName(targetName)
        .targetStatus(targetStatus)
        .targetSaleStartAt(targetSaleStartAt)
        .targetSaleEndAt(targetSaleEndAt)
        .type(type)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .timeSaleDetails(details)
        .build();
  }

  public static RegisterPromotionCommand of(
      String sub,
      PromotionTargetType targetType,
      String targetId,
      String targetName,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      PromotionType type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt) {
    return RegisterPromotionCommand.builder()
        .sub(sub)
        .targetType(targetType)
        .targetId(targetId)
        .targetName(targetName)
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
