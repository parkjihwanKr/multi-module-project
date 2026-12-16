package com.memecommerce.promotion.app.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.app.query.policy.GetPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionMonthlyScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionImageRef;
import com.memecommerce.promotion.domain.entity.PromotionImageRefStatus;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class GetPromotionApplicationServiceImplV1Test {

  @Test
  void includesSubmittedFinalImageInPromotionDetailResponse() {
    Instant now = Instant.parse("2026-09-20T00:00:00Z");
    Promotion promotion = Promotion.builder()
        .id("promotion-image-1")
        .targetType(PromotionTargetType.PRODUCT)
        .targetId("product-1")
        .type(PromotionType.MAIN_BANNER)
        .status(PromotionStatus.FINALS_REQUESTER_PENDING)
        .imageRef(PromotionImageRef.of(
            "file-1", "private-bucket", "promotion/final.png", "image/png", 1024L,
            true, PromotionImageRefStatus.PENDING, null, now, now))
        .mobileImageRef(PromotionImageRef.of(
            "file-mobile", "public-bucket", "promotion/mobile.png", "image/png", 512L,
            false, PromotionImageRefStatus.PENDING, null, now, now))
        .build();
    PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class,
        (proxy, method, args) -> "getById".equals(method.getName())
            ? promotion : defaultValue(method.getReturnType()));
    GetPromotionApplicationServiceImplV1 service = new GetPromotionApplicationServiceImplV1(
        queryService,
        new GetPromotionPolicyImplV1(Clock.systemUTC()),
        proxy(UserQueryOutboundPortV1.class, (proxy, method, args) -> defaultValue(method.getReturnType())),
        proxy(CommerceMetricCommandOutboundPortV1.class, (proxy, method, args) -> 0L));

    var response = service.get(promotion.getId());

    assertEquals("file-1", response.getImageRef().getFileId());
    assertEquals("promotion/final.png", response.getImageRef().getFileKey());
    assertEquals("PENDING", response.getImageRef().getStatus());
    assertEquals("file-mobile", response.getMobileImageRef().getFileId());
    assertEquals("promotion/mobile.png", response.getMobileImageRef().getFileKey());
  }

  @Test
  void doesNotIncreaseViewCountForFinalApprovalPendingPromotions() {
    for (PromotionStatus status : List.of(
        PromotionStatus.FINALS_PENDING,
        PromotionStatus.FINALS_REQUESTER_PENDING)) {
      AtomicInteger viewCountCalls = new AtomicInteger();
      Promotion promotion = Promotion.builder()
          .id("promotion-" + status.getCode())
          .targetType(PromotionTargetType.PRODUCT)
          .targetId("product-1")
          .type(PromotionType.MAIN_BANNER)
          .status(status)
          .build();
      PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class,
          (proxy, method, args) -> "getById".equals(method.getName())
              ? promotion : defaultValue(method.getReturnType()));
      CommerceMetricCommandOutboundPortV1 metricPort = proxy(CommerceMetricCommandOutboundPortV1.class,
          (proxy, method, args) -> {
            viewCountCalls.incrementAndGet();
            return 0L;
          });
      GetPromotionApplicationServiceImplV1 service = new GetPromotionApplicationServiceImplV1(
          queryService,
          new GetPromotionPolicyImplV1(Clock.systemUTC()),
          proxy(UserQueryOutboundPortV1.class, (proxy, method, args) -> defaultValue(method.getReturnType())),
          metricPort);

      service.get(promotion.getId());

      assertEquals(0, viewCountCalls.get());
    }
  }

  @Test
  void returnsPromotionDetailWhenViewCountMetricUpdateFails() {
    Promotion promotion = Promotion.builder()
        .id("promotion-metric-failure")
        .targetType(PromotionTargetType.PRODUCT)
        .targetId("product-1")
        .type(PromotionType.MAIN_BANNER)
        .status(PromotionStatus.REQUESTER_APPROVED)
        .build();
    PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class,
        (proxy, method, args) -> "getById".equals(method.getName())
            ? promotion : defaultValue(method.getReturnType()));
    CommerceMetricCommandOutboundPortV1 metricPort = proxy(CommerceMetricCommandOutboundPortV1.class,
        (proxy, method, args) -> { throw new IllegalStateException("metric table unavailable"); });
    GetPromotionApplicationServiceImplV1 service = new GetPromotionApplicationServiceImplV1(
        queryService,
        new GetPromotionPolicyImplV1(Clock.systemUTC()),
        proxy(UserQueryOutboundPortV1.class, (proxy, method, args) -> defaultValue(method.getReturnType())),
        metricPort);

    var response = service.get(promotion.getId());

    assertEquals("promotion-metric-failure", response.getId());
  }

  @Test
  void mapsPromotionWithoutPreviousStatusOrCancelReason() {
    Promotion promotion = Promotion.builder()
        .id("promotion-1")
        .targetId("product-1")
        .targetName("고양이 티셔츠")
        .userSub("seller-1")
        .status(PromotionStatus.PAYMENT_PENDING)
        .build();
    PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class,
        (proxy, method, args) -> "getMyPromotionPage".equals(method.getName())
            ? PageResult.of(List.of(promotion), null) : defaultValue(method.getReturnType()));
    UserQueryOutboundPortV1 userPort = proxy(UserQueryOutboundPortV1.class,
        (proxy, method, args) -> defaultValue(method.getReturnType()));
    CommerceMetricCommandOutboundPortV1 metricPort = proxy(CommerceMetricCommandOutboundPortV1.class,
        (proxy, method, args) -> 0L);
    GetPromotionApplicationServiceImplV1 service = new GetPromotionApplicationServiceImplV1(
        queryService, new GetPromotionPolicyImplV1(Clock.systemUTC()), userPort, metricPort);

    var response = service.getMyPromotionPage(
        com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest.of(
            "seller-1", PageRequest.of(5, null)));

    assertEquals(1, response.getItems().size());
    assertNull(response.getItems().get(0).getPreviousStatus());
    assertNull(response.getItems().get(0).getCancelReason());
    assertEquals("고양이 티셔츠", response.getItems().get(0).getTargetName());
  }

  @Test
  void mapsPromotionWithoutStatusWithoutFailingTheEntirePage() {
    Promotion promotion = Promotion.builder().id("invalid-promotion").build();
    PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class,
        (proxy, method, args) -> "getMyPromotionPage".equals(method.getName())
            ? PageResult.of(List.of(promotion), null) : defaultValue(method.getReturnType()));
    UserQueryOutboundPortV1 userPort = proxy(UserQueryOutboundPortV1.class,
        (proxy, method, args) -> defaultValue(method.getReturnType()));
    CommerceMetricCommandOutboundPortV1 metricPort = proxy(CommerceMetricCommandOutboundPortV1.class,
        (proxy, method, args) -> 0L);
    GetPromotionApplicationServiceImplV1 service = new GetPromotionApplicationServiceImplV1(
        queryService, new GetPromotionPolicyImplV1(Clock.systemUTC()), userPort, metricPort);

    var response = service.getMyPromotionPage(
        com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest.of(
            "seller-1", PageRequest.of(5, null)));

    assertNull(response.getItems().get(0).getStatus());
  }

  @Test
  void includesWeeksCrossingBothMonthBoundariesAndMarksFullWeekUnavailable() {
    PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class, (proxy, method, args) -> {
      if ("getOverlappingRegistrationPeriods".equals(method.getName())) {
        return List.of(
            promotion("2026-08-31T00:00:00Z", "2026-09-05T23:59:00Z"),
            promotion("2026-08-31T00:00:00Z", "2026-09-05T23:59:00Z"),
            promotion("2026-08-31T00:00:00Z", "2026-09-05T23:59:00Z"),
            promotion("2026-08-31T00:00:00Z", "2026-09-05T23:59:00Z"),
            promotion("2026-08-31T00:00:00Z", "2026-09-05T23:59:00Z"),
            promotion("2026-08-31T00:00:00Z", "2026-09-05T23:59:00Z"),
            promotion("2026-08-31T00:00:00Z", "2026-09-05T23:59:00Z"));
      }
      return defaultValue(method.getReturnType());
    });
    UserQueryOutboundPortV1 userPort = proxy(UserQueryOutboundPortV1.class,
        (proxy, method, args) -> defaultValue(method.getReturnType()));
    CommerceMetricCommandOutboundPortV1 metricPort = proxy(CommerceMetricCommandOutboundPortV1.class,
        (proxy, method, args) -> 0L);
    GetPromotionApplicationServiceImplV1 service = new GetPromotionApplicationServiceImplV1(
        queryService,
        new GetPromotionPolicyImplV1(Clock.fixed(Instant.parse("2026-08-01T00:00:00Z"), ZoneOffset.UTC)),
        userPort,
        metricPort);

    var response = service.getMonthlySchedule(
        GetPromotionMonthlyScheduleRequest.of(
            "seller-1", "MAIN_BANNER", "2026-09", "Asia/Seoul"));

    assertEquals(5, response.getWeeks().size());
    assertEquals("2026-08-31", response.getWeeks().get(0).getStartDate());
    assertEquals("2026-09-06", response.getWeeks().get(0).getEndDate());
    assertFalse(response.getWeeks().get(0).isAvailable());
    assertEquals(7, response.getWeeks().get(0).getLimit());
    assertEquals("2026-09-28", response.getWeeks().get(4).getStartDate());
    assertEquals("2026-10-04", response.getWeeks().get(4).getEndDate());
  }

  @Test
  void excludesWeeksBeforeTheNextMonday() {
    PromotionQueryServiceV1 queryService = proxy(PromotionQueryServiceV1.class, (proxy, method, args) -> {
      if ("getOverlappingRegistrationPeriods".equals(method.getName())) {
        return List.of();
      }
      return defaultValue(method.getReturnType());
    });
    UserQueryOutboundPortV1 userPort = proxy(UserQueryOutboundPortV1.class,
        (proxy, method, args) -> defaultValue(method.getReturnType()));
    CommerceMetricCommandOutboundPortV1 metricPort = proxy(CommerceMetricCommandOutboundPortV1.class,
        (proxy, method, args) -> 0L);
    GetPromotionApplicationServiceImplV1 service = new GetPromotionApplicationServiceImplV1(
        queryService,
        new GetPromotionPolicyImplV1(Clock.fixed(Instant.parse("2026-09-14T00:00:00Z"), ZoneOffset.UTC)),
        userPort,
        metricPort);

    var response = service.getMonthlySchedule(
        GetPromotionMonthlyScheduleRequest.of(
            "seller-1", "MAIN_BANNER", "2026-09", "Asia/Seoul"));

    assertEquals(2, response.getWeeks().size());
    assertEquals("2026-09-21", response.getWeeks().get(0).getStartDate());
    assertEquals("2026-09-28", response.getWeeks().get(1).getStartDate());
  }

  private static Promotion promotion(String startAt, String endAt) {
    return Promotion.builder()
        .startAt(Instant.parse(startAt))
        .endAt(Instant.parse(endAt))
        .build();
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }

  private static Object defaultValue(Class<?> returnType) {
    if (returnType == boolean.class) return false;
    if (returnType == int.class) return 0;
    if (returnType == long.class) return 0L;
    return null;
  }
}
