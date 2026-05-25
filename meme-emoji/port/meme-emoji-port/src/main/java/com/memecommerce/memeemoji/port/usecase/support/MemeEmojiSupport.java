package com.memecommerce.memeemoji.port.usecase.support;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MemeEmojiSupport {

  private static final BigDecimal DEFAULT_FEE_RATE = new BigDecimal("0.10");

  private MemeEmojiSupport() {}

  public static BigDecimal calculateDefaultFee(BigDecimal price) {
    if (price == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "price");
    }

    return price
        .multiply(DEFAULT_FEE_RATE)
        .setScale(0, RoundingMode.HALF_UP);
  }
}
