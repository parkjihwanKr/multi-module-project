package com.memecommerce.promotion.port.export.usecase.command;

import java.util.Objects;

/** 이미 등록된 프로모션에 운영자가 제작한 이미지를 연결한다. */
public record RegisterPromotionImageCommand(String promotionId, PromotionImageCommand image) {
  public RegisterPromotionImageCommand {
    if (promotionId == null || promotionId.isBlank()) {
      throw new IllegalArgumentException("promotionId is required");
    }
    Objects.requireNonNull(image, "image");
  }
}
