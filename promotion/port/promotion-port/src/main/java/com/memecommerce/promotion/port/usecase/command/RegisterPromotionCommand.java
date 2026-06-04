package com.memecommerce.promotion.port.usecase.command;

import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionCommand {

  private final String sub;
  private final PromotionTargetType targetType;
  private final String targetId;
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
    this.type = type;
    this.title = title;
    this.description = description;
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
  }

  public static RegisterPromotionCommand from(RegisterPromotionRequest request){
    return RegisterPromotionCommand.builder()
        .sub(request.getSub())
        .targetType(request.getTargetType())
        .targetId(request.getTargetId())
        .type(request.getType())
        .title(request.getTitle())
        .description(request.getDescription())
        .promotionFee(request.getPromotionFee())
        .startAt(request.getStartAt())
        .endAt(request.getEndAt())
        .build();
  }
}
