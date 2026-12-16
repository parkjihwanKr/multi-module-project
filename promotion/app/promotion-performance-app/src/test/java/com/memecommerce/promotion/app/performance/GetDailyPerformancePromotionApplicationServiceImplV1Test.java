package com.memecommerce.promotion.app.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionPerformanceRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceQueryServiceV1;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class GetDailyPerformancePromotionApplicationServiceImplV1Test {
  @Test
  void calculatesPromotionPerformanceFromCapturedCounts() {
    PromotionQueryServiceV1 promotions = proxy(PromotionQueryServiceV1.class, (proxy, method, args) -> "getById".equals(method.getName()) ? promotion() : null);
    DailyPromotionPerformanceQueryServiceV1 daily = proxy(DailyPromotionPerformanceQueryServiceV1.class, (proxy, method, args) -> List.of());
    UserQueryOutboundPortV1 users = proxy(UserQueryOutboundPortV1.class, (proxy, method, args) -> UserIdentitySnapshot.of("user-1", "seller-1", "SELLER", "판매자"));
    OrderOutboundPortV1 orders = proxy(OrderOutboundPortV1.class, (proxy, method, args) -> 0L);
    CommerceMetricQueryOutboundPortV1 metrics = proxy(CommerceMetricQueryOutboundPortV1.class, (proxy, method, args) -> 0L);
    var service = new GetDailyPerformancePromotionApplicationServiceImplV1(promotions, daily, users, orders, metrics, Clock.fixed(Instant.parse("2026-09-10T00:00:00Z"), ZoneOffset.UTC));
    var response = service.getPerformance(GetPromotionPerformanceRequest.of("seller-1", "promotion-1"));
    assertEquals(30L, response.getPromotionPeriod().getViewCount());
    assertEquals(5L, response.getPromotionPeriod().getOrderCount());
    assertEquals(20L, response.getComparedPeriod().getIncreasedViewCount());
  }

  @Test
  void usesLatestDailySnapshotAndMapsTargetAndDailyResponseFields() {
    PromotionQueryServiceV1 promotions = proxy(PromotionQueryServiceV1.class, (proxy, method, args) -> "getById".equals(method.getName()) ? promotionWithoutAfterCounts() : null);
    DailyPromotionPerformanceQueryServiceV1 daily = proxy(DailyPromotionPerformanceQueryServiceV1.class, (proxy, method, args) -> List.of(
        dailyPerformance("2026-09-01", 15L, 3L, 5L, 1L),
        dailyPerformance("2026-09-02", 40L, 7L, 25L, 4L)));
    UserQueryOutboundPortV1 users = proxy(UserQueryOutboundPortV1.class, (proxy, method, args) -> UserIdentitySnapshot.of("user-1", "seller-1", "SELLER", "판매자"));
    OrderOutboundPortV1 orders = proxy(OrderOutboundPortV1.class, (proxy, method, args) -> { throw new AssertionError("일별 누적 주문 수가 있으면 주문 집계를 호출하면 안 됩니다."); });
    CommerceMetricQueryOutboundPortV1 metrics = proxy(CommerceMetricQueryOutboundPortV1.class, (proxy, method, args) -> { throw new AssertionError("일별 누적 조회 수가 있으면 조회 집계를 호출하면 안 됩니다."); });

    var service = new GetDailyPerformancePromotionApplicationServiceImplV1(promotions, daily, users, orders, metrics, Clock.fixed(Instant.parse("2026-09-10T00:00:00Z"), ZoneOffset.UTC));
    var response = service.getPerformance(GetPromotionPerformanceRequest.of("seller-1", "promotion-1"));

    assertEquals("promotion-1", response.getPromotionId());
    assertEquals("product-1", response.getItemId());
    assertEquals("PRODUCT", response.getItemType());
    assertEquals("상품", response.getItemName());
    assertEquals("2026-09-01T00:00:00Z", response.getPromotionPeriod().getStartedAt());
    assertEquals("2026-09-01T01:00:00Z", response.getPromotionPeriod().getEndedAt());
    assertEquals(30L, response.getPromotionPeriod().getViewCount());
    assertEquals(5L, response.getPromotionPeriod().getOrderCount());
    assertEquals(10L, response.getComparedPeriod().getViewCount());
    assertEquals(2L, response.getComparedPeriod().getOrderCount());
    assertEquals("2026-09-01", response.getDailyPerformances().get(0).getDate());
    assertEquals(5L, response.getDailyPerformances().get(0).getViewCount());
    assertEquals(1L, response.getDailyPerformances().get(0).getOrderCount());
    assertEquals("2026-09-02", response.getDailyPerformances().get(1).getDate());
    assertEquals(25L, response.getDailyPerformances().get(1).getViewCount());
    assertEquals(4L, response.getDailyPerformances().get(1).getOrderCount());
  }

  private static Promotion promotion() { Instant now = Instant.parse("2026-09-01T00:00:00Z"); return Promotion.builder().id("promotion-1").userSub("seller-1").targetType(PromotionTargetType.PRODUCT).targetId("product-1").targetName("상품").type(PromotionType.MAIN_BANNER).status(PromotionStatus.ENDED).title("프로모션").promotionFee(BigDecimal.ONE).beforePromotionViewCount(10L).beforePromotionOrderCount(2L).afterPromotionViewCount(40L).afterPromotionOrderCount(7L).startAt(now).endAt(now.plusSeconds(3600)).createdAt(now).updatedAt(now).build(); }
  private static Promotion promotionWithoutAfterCounts() { Instant now = Instant.parse("2026-09-01T00:00:00Z"); return Promotion.builder().id("promotion-1").userSub("seller-1").targetType(PromotionTargetType.PRODUCT).targetId("product-1").targetName("상품").type(PromotionType.MAIN_BANNER).status(PromotionStatus.ENDED).title("프로모션 제목").promotionFee(BigDecimal.ONE).beforePromotionViewCount(10L).beforePromotionOrderCount(2L).startAt(now).endAt(now.plusSeconds(3600)).createdAt(now).updatedAt(now).build(); }
  private static DailyPromotionPerformance dailyPerformance(String date, Long cumulativeViews, Long cumulativeOrders, Long dailyViews, Long dailyOrders) { return DailyPromotionPerformance.builder().promotionId("promotion-1").aggregationDate(date).cumulativeViewCount(cumulativeViews).cumulativeOrderCount(cumulativeOrders).dailyViewCount(dailyViews).dailyOrderCount(dailyOrders).aggregatedAt(Instant.parse(date + "T00:00:00Z")).build(); }
  @SuppressWarnings("unchecked") private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) { return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler); }
}
