package com.memecommerce.promotion.port.export.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionCommand {

  private final String id;
  private final String sub;
  private final PromotionImageCommand image;
  private final String targetType;
  private final String targetId;
  private final String targetName;
  private final String targetStatus;
  private final Instant targetSaleStartAt;
  private final Instant targetSaleEndAt;
  private final String type;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;

  @Builder
  private RegisterPromotionCommand(
      String id,
      String sub,
      PromotionImageCommand image,
      String targetType,
      String targetId,
      String targetName,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      String type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt
  ) {
    this.id = id;
    this.sub = sub;
    this.image = image;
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

  public static RegisterPromotionCommand of(
      String id,
      String sub,
      PromotionImageCommand image,
      String targetType,
      String targetId,
      String targetName,
      String targetStatus,
      Instant targetSaleStartAt,
      Instant targetSaleEndAt,
      String type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt
  ) {
    return RegisterPromotionCommand.builder()
        .id(id)
        .sub(sub)
        .image(image)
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
