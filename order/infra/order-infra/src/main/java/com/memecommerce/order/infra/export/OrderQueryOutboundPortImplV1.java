package com.memecommerce.order.infra.export;

import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.usecase.snapshot.OrderSnapshot;
import com.memecommerce.order.port.usecase.snapshot.OrderSummaryHistorySnapshot;
import lombok.RequiredArgsConstructor;
import java.time.Instant;
import java.time.LocalDate;

@RequiredArgsConstructor
public class OrderQueryOutboundPortImplV1 implements OrderQueryOutboundPortV1 {
  private final OrderQueryRepositoryV1 orderQueryRepository;

  @Override
  public OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey) {
    Order order = findById(id);
    if (!order.getStatus().equals(OrderStatus.PREPARE)) {
      throw new OrderCustomException(OrderExceptionCode.STATUS_IS_NOT_PREPARE);
    }
    OrderAssert.assertPrepareIdempotencyKey(order.getIdempotencyKey());
    String normalizedIdempotencyKey = OrderAssert.normalizePrepareIdempotencyKey(idempotencyKey);
    if (!order.getIdempotencyKey().equals(normalizedIdempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
    return OrderSnapshot.from(order);
  }

  @Override
  public OrderSnapshot getById(String id) {
    Order order = findById(id);
    return OrderSnapshot.from(order);
  }

  @Override
  public long countPaidByProductIdUntil(String productId, Instant paidUntil) {
    return orderQueryRepository.countPaidByProductIdUntil(productId, paidUntil);
  }

  @Override
  public long countPaidByProductIdOnDate(String productId, LocalDate aggregationDate) {
    return orderQueryRepository.countPaidByProductIdOnDate(productId, aggregationDate);
  }

  @Override
  public OrderSummaryHistorySnapshot getSummaryHistorySnapshotBySub(String sub) {
    return OrderSummaryHistorySnapshot.of(
        orderQueryRepository.findSummaryBySub(sub).orElse(null),
        orderQueryRepository.findRecentHistorySummariesBySub(sub, 6));
  }

  private Order findById(String id){
    return orderQueryRepository.findById(id).orElseThrow(
        () -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }
}
