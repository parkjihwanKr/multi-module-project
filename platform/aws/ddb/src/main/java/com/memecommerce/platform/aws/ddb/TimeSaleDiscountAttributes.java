package com.memecommerce.platform.aws.ddb;

import com.memecommerce.common.domain.pricing.TimeSaleDiscount;
import com.memecommerce.common.domain.pricing.TimeSaleDiscountRate;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class TimeSaleDiscountAttributes {
  private TimeSaleDiscountAttributes() {}
  public static TimeSaleDiscount read(Map<String, AttributeValue> item) {
    if (!item.containsKey("discountRate") || "0".equals(item.get("discountRate").n())) return TimeSaleDiscount.none();
    return TimeSaleDiscount.of(TimeSaleDiscountRate.fromPercent(Integer.parseInt(item.get("discountRate").n())),
        item.get("timeSalePromotionId").s(), Instant.ofEpochMilli(Long.parseLong(item.get("timeSaleStartAt").n())),
        Instant.ofEpochMilli(Long.parseLong(item.get("timeSaleEndAt").n())));
  }
  public static void write(Map<String, AttributeValue> item, TimeSaleDiscount discount) {
    if (discount == null || discount.getRate() == TimeSaleDiscountRate.NONE) return;
    item.put("discountRate", AttributeValue.fromN(Integer.toString(discount.getRate().getPercent())));
    item.put("timeSalePromotionId", AttributeValue.fromS(discount.getPromotionId()));
    item.put("timeSaleStartAt", AttributeValue.fromN(Long.toString(discount.getStartAt().toEpochMilli())));
    item.put("timeSaleEndAt", AttributeValue.fromN(Long.toString(discount.getEndAt().toEpochMilli())));
  }
}
