package com.memecommerce.promotion.domain.validator;

import com.memecommerce.promotion.domain.entity.TimeSaleStockAllocation;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.math.BigDecimal;
import java.time.*;
import java.util.HashSet;
import java.util.List;

public final class TimeSalePromotionPolicy {
  public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  public static final BigDecimal FEE = BigDecimal.valueOf(1000);
  private TimeSalePromotionPolicy() {}
  public static void validatePeriod(Instant start, Instant end, ZoneId zone) {
    if (start == null || end == null || !ZONE.equals(zone)) invalid("타임세일 시간대는 Asia/Seoul이어야 합니다.");
    var s = start.atZone(ZONE); var e = end.atZone(ZONE);
    if (!s.toLocalDate().equals(e.toLocalDate()) || !s.toLocalTime().equals(LocalTime.of(16, 30))
        || !e.toLocalTime().equals(LocalTime.of(17, 15)))
      invalid("타임세일은 같은 날짜의 16:30:00부터 17:15:00까지만 등록할 수 있습니다.");
  }
  public static void validateAllocations(String targetType, List<TimeSaleStockAllocation> allocations) {
    if ("EMOJI".equals(targetType) || "MEME_EMOJI".equals(targetType)) {
      if (allocations != null && !allocations.isEmpty()) invalid("디지털 타임세일에는 상품 재고 옵션을 배정할 수 없습니다.");
      return;
    }
    if (!"PRODUCT".equals(targetType) || allocations == null || allocations.isEmpty() || allocations.size() > 10)
      invalid("타임세일은 PRODUCT 상품에 옵션별 재고 배정 1~10개가 필요합니다.");
    var ids = new HashSet<String>();
    for (var allocation : allocations) {
      if (allocation == null || !ids.add(allocation.inventoryId("product")))
        invalid("타임세일 재고 옵션은 중복 없이 지정해야 합니다.");
    }
  }
  public static void invalid(String message) {
    throw new PromotionCustomException(PromotionExceptionCode.INVALID_REGISTRATION_REQUEST, message);
  }
}
