package com.memecommerce.promotion.port.usecase.command;

import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RegisterPromotionCommand {

  private final String sub;
  private final String productId;
  private final String type;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;

  @Builder
  private RegisterPromotionCommand(
      String sub,
      String productId,
      String type,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt
  ) {
    this.sub = sub;
    this.productId = productId;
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
        .productId(request.getProductId())
        .type(request.getType().getCode())
        .title(request.getTitle())
        .description(request.getDescription())
        .promotionFee(request.getPromotionFee())
        .startAt(request.getStartAt())
        .endAt(request.getEndAt())
        .build();
  }
}
