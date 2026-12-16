package com.memecommerce.common.domain.pricing;

import java.math.BigDecimal;
import java.time.Instant;

public final class TimeSaleDiscount {
  private final TimeSaleDiscountRate rate;
  private final String promotionId;
  private final Instant startAt;
  private final Instant endAt;
  private TimeSaleDiscount(
      TimeSaleDiscountRate rate, String promotionId, Instant startAt, Instant endAt) {
    this.rate = rate;
    this.promotionId = promotionId;
    this.startAt = startAt;
    this.endAt = endAt;
  }
  public static TimeSaleDiscount none() { return new TimeSaleDiscount(TimeSaleDiscountRate.NONE, "", null, null); }
  public static TimeSaleDiscount of(TimeSaleDiscountRate rate, String promotionId, Instant startAt, Instant endAt) {
    if (rate == null || rate == TimeSaleDiscountRate.NONE || promotionId == null || promotionId.isBlank()
        || startAt == null || endAt == null || !endAt.isAfter(startAt)) throw new IllegalArgumentException("타임세일 할인 정보가 올바르지 않습니다.");
    return new TimeSaleDiscount(rate, promotionId, startAt, endAt);
  }
  public TimeSaleDiscountRate getRate() { return rate; }
  public String getPromotionId() { return promotionId; }
  public Instant getStartAt() { return startAt; }
  public Instant getEndAt() { return endAt; }
  public boolean isActive(Instant now) { return rate != TimeSaleDiscountRate.NONE && now != null && !now.isBefore(startAt) && now.isBefore(endAt); }
  public int activeRate(Instant now) { return isActive(now) ? rate.getPercent() : 0; }
  public BigDecimal priceAt(BigDecimal originalPrice, Instant now) { return isActive(now) ? rate.apply(originalPrice) : originalPrice; }
}
