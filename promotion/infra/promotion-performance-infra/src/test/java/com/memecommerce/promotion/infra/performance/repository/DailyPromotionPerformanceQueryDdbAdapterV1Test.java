package com.memecommerce.promotion.infra.performance.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.promotion.domain.entity.DailyPromotionPerformance;
import com.memecommerce.promotion.infra.ddb.mapper.DailyPromotionPerformanceItemMapper;
import com.memecommerce.promotion.infra.performance.validator.DailyPromotionPerformanceValidator;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

class DailyPromotionPerformanceQueryDdbAdapterV1Test {
  @Test
  void queriesDailyPerformanceByPromotionIdInAscendingDateOrder() {
    AtomicReference<QueryRequest> captured = new AtomicReference<>();
    DynamoDbClient client =
        (DynamoDbClient)
            Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {DynamoDbClient.class},
                (proxy, method, args) -> {
                  if ("query".equals(method.getName())) {
                    captured.set((QueryRequest) args[0]);
                    return QueryResponse.builder()
                        .items(
                            List.of(
                                DailyPromotionPerformanceItemMapper.toItem(
                                    performance("2026-09-01", 15L, 3L, 5L, 1L)),
                                DailyPromotionPerformanceItemMapper.toItem(
                                    performance("2026-09-02", 40L, 7L, 25L, 4L))))
                        .build();
                  }
                  if ("serviceName".equals(method.getName())) return "DynamoDb";
                  return null;
                });
    DailyPromotionPerformanceQueryDdbAdapterV1 repository =
        new DailyPromotionPerformanceQueryDdbAdapterV1(
            client, "PerformanceTable", new DailyPromotionPerformanceValidator());
    List<DailyPromotionPerformance> performances = repository.getList("promotion-1");
    assertEquals("PerformanceTable", captured.get().tableName());
    assertEquals(true, captured.get().scanIndexForward());
    assertEquals("promotion-1", captured.get().expressionAttributeValues().get(":promotionId").s());
    assertEquals(2, performances.size());
    assertEquals("2026-09-01", performances.get(0).getAggregationDate());
    assertEquals(5L, performances.get(0).getDailyViewCount());
    assertEquals(1L, performances.get(0).getDailyOrderCount());
    assertEquals("2026-09-02", performances.get(1).getAggregationDate());
    assertEquals(40L, performances.get(1).getCumulativeViewCount());
    assertEquals(7L, performances.get(1).getCumulativeOrderCount());
  }

  private static DailyPromotionPerformance performance(
      String date, Long cumulativeViews, Long cumulativeOrders, Long dailyViews, Long dailyOrders) {
    return DailyPromotionPerformance.builder()
        .promotionId("promotion-1")
        .aggregationDate(date)
        .cumulativeViewCount(cumulativeViews)
        .cumulativeOrderCount(cumulativeOrders)
        .dailyViewCount(dailyViews)
        .dailyOrderCount(dailyOrders)
        .aggregatedAt(Instant.parse(date + "T00:00:00Z"))
        .build();
  }
}
