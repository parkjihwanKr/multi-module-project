package com.memecommerce.promotion.domain.validator;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.promotion.domain.entity.TimeSaleStockAllocation;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class TimeSalePromotionPolicyTest {
  @Test void digitalTimeSaleDoesNotRequirePhysicalStockAllocations() {
    assertDoesNotThrow(() -> TimeSalePromotionPolicy.validateAllocations("EMOJI", List.of()));
    assertDoesNotThrow(() -> TimeSalePromotionPolicy.validateAllocations("MEME_EMOJI", null));
    assertThrows(PromotionCustomException.class, () -> TimeSalePromotionPolicy.validateAllocations("EMOJI_PACK", List.of()));
  }
  private final Instant start = Instant.parse("2026-10-19T07:30:00Z");
  private final Instant end = Instant.parse("2026-10-19T08:15:00Z");

  @Test void acceptsExactSeoulWindow() {
    assertDoesNotThrow(() -> TimeSalePromotionPolicy.validatePeriod(start,end,ZoneId.of("Asia/Seoul")));
    assertEquals("1000",TimeSalePromotionPolicy.FEE.toPlainString());
  }
  @Test void rejectsEarlyStartAndLaterEnd() {
    assertThrows(PromotionCustomException.class,() -> TimeSalePromotionPolicy.validatePeriod(start.minusSeconds(1),end,TimeSalePromotionPolicy.ZONE));
    assertThrows(PromotionCustomException.class,() -> TimeSalePromotionPolicy.validatePeriod(start,end.plusSeconds(1),TimeSalePromotionPolicy.ZONE));
  }
  @Test void rejectsPreviousMorningWindow() {
    assertThrows(PromotionCustomException.class, () -> TimeSalePromotionPolicy.validatePeriod(
        Instant.parse("2026-10-19T01:00:00Z"), Instant.parse("2026-10-19T02:59:59Z"), TimeSalePromotionPolicy.ZONE));
  }
  @Test void rejectsAnotherDayAndTimezone() {
    assertThrows(PromotionCustomException.class,() -> TimeSalePromotionPolicy.validatePeriod(start,end.plusSeconds(86400),TimeSalePromotionPolicy.ZONE));
    assertThrows(PromotionCustomException.class,() -> TimeSalePromotionPolicy.validatePeriod(start,end,ZoneId.of("UTC")));
  }
  @Test void rejectsDuplicateOptionsAndNonProductTarget() {
    var option = new TimeSaleStockAllocation("BLACK","M",10L);
    assertThrows(PromotionCustomException.class,() -> TimeSalePromotionPolicy.validateAllocations("PRODUCT",List.of(option,option)));
    assertThrows(PromotionCustomException.class,() -> TimeSalePromotionPolicy.validateAllocations("EMOJI",List.of(option)));
    assertThrows(PromotionCustomException.class,() -> TimeSalePromotionPolicy.validateAllocations("PRODUCT",List.of()));
  }
}
