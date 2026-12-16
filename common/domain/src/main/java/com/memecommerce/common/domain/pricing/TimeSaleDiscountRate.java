package com.memecommerce.common.domain.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum TimeSaleDiscountRate {
  NONE(0),
  PERCENT_10(10),
  PERCENT_15(15),
  PERCENT_20(20),
  PERCENT_25(25),
  PERCENT_30(30),
  PERCENT_35(35),
  PERCENT_40(40),
  PERCENT_45(45),
  PERCENT_50(50);

  private final int percent;
  TimeSaleDiscountRate(int percent) {
    this.percent = percent;
  }

  public int getPercent() {
    return percent;
  }

  public static TimeSaleDiscountRate fromPercent(int percent) {
    for (var rate : values()) {
      if (rate.percent == percent && rate != NONE) return rate;
    }
    throw new IllegalArgumentException("타임세일 할인율은 10~50%에서 5% 단위로 지정해야 합니다.");
  }
  public static TimeSaleDiscountRate fromInput(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("타임세일 할인율은 필수입니다.");
    }
    if (!value.matches("[1-9][0-9]")) {
      throw new IllegalArgumentException("타임세일 할인율은 정수 백분율로 입력해 주세요.");
    }
    return fromPercent(Integer.parseInt(value));
  }

  public BigDecimal apply(BigDecimal price) {
    if (price == null || price.signum() < 0 || price.stripTrailingZeros().scale() > 0) {
      throw new IllegalArgumentException("상품 가격은 0 이상의 원 단위 정수여야 합니다.");
    }
    if (this == NONE) return price;

    // 1) 원 미만을 버려 실제 할인율이 표시 할인율보다 작아지지 않게 한다.
    return price.multiply(BigDecimal.valueOf(100 - percent))
        .divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN);
  }
}
