package com.memecommerce.order.port.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import java.util.List;
import java.time.LocalDate;
import java.util.Optional;
import java.time.Instant;

public interface OrderQueryRepositoryV1 {
  Optional<Order> existingOrderOpt(String productId, String orderedSub);
  Optional<Order> findById(String id);
  Optional<Order> findByIdempotencyKey(String idempotencyKey);
  PageResult<Order> findMyOrderPage(
      String orderedSub, String status, List<OrderType> orderTypes, PageRequest pageRequest);
  PageResult<Order> findMyProductOrderPage(
      String itemOwnerSub, String status, List<OrderType> orderTypes, PageRequest pageRequest);
  long countPaidByProductIdUntil(String productId, Instant paidUntil);
  long countPaidByProductIdOnDate(String productId, LocalDate aggregationDate);
  Optional<OrderSummary> findSummaryBySub(String sub);
  List<OrderHistorySummary> findRecentHistorySummariesBySub(String sub, int limit);
}
