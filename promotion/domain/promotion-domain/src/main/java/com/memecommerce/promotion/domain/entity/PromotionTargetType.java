package com.memecommerce.promotion.domain.entity;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.util.Locale;
import lombok.Getter;

@Getter
public enum PromotionTargetType {
  PRODUCT,
  EMOJI,
  MEME_EMOJI,
  MEME_EMOJI_PACK,
  EMOJI_PACK;

  public String getCode() {
    return name();
  }

  public static PromotionTargetType from(String value) {
    if (value == null || value.isBlank()) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, "targetType");
    }
    try {
      return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
    } catch (IllegalArgumentException e) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT, "targetType");
    }
  }
}
