package com.memecommerce.order.infra.event.export.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.event.export.repository.OrderOutboundDdbAdapterV1;
import com.memecommerce.order.port.export.service.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummaryHistorySnapshot;
import com.memecommerce.order.port.export.usecase.command.CompleteRefundOrderCommand;
import com.memecommerce.order.port.export.usecase.command.PatchItemOwnerNicknameCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentPaymentPendingOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutRefundRequestedOrderOutboxCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderExportServiceImplV1 implements OrderOutboundPortV1, OrderCommandOutboundPortV1 {
  private final Clock clock;
  private final OrderOutboundDdbAdapterV1 adapter;

  @Override
  public void putPaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command) {
    adapter.putOutboxRequested(command, Instant.now(clock));
  }

  @Override
  public void putPaymentPendingOutbox(PutPaymentPaymentPendingOrderOutboxCommand command) {
    adapter.putPaymentPendingOutbox(command, Instant.now(clock));
  }

  @Override
  public OrderSnapshot putRefundRequestedOutbox(PutRefundRequestedOrderOutboxCommand command) {
    Order order = adapter.putRefundRequestedOutbox(command, Instant.now(clock));
    return OrderSnapshot.from(order);
  }

  @Override
  public void completeRefund(CompleteRefundOrderCommand command) {
    adapter.completeRefund(command, Instant.now(clock));
  }

  @Override
  public void claimLinePayment(
      String id, String sub, String key, String paymentKey, String provider, String currency) {
    adapter.claimLinePayment(id, sub, key, paymentKey, provider, currency, Instant.now(clock));
  }

  @Override
  public void failLinePayment(String id, String key) {
    adapter.failLinePayment(id, key, Instant.now(clock));
  }

  @Override
  public void completeLinePayment(String id, String key) {
    adapter.completeLinePayment(id, key, Instant.now(clock));
  }

  @Override
  public OrderSnapshot getById(String id) {
    Order order =
        adapter
            .findById(id)
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    return OrderSnapshot.from(order);
  }

  @Override
  public boolean hasPurchasedCatalogItem(
      String orderedSub, String targetItemId, String currentOrderId) {
    return adapter.hasPurchasedCatalogItem(orderedSub, targetItemId, currentOrderId);
  }

  @Override
  public long countPaidByTargetIdUntil(String targetId, Instant paidUntil) {
    return adapter.countPaidByTargetIdUntil(targetId, paidUntil);
  }

  @Override
  public long countPaidByTargetIdOnDate(String targetId, LocalDate aggregationDate) {
    return adapter.countPaidByTargetIdOnDate(targetId, aggregationDate);
  }

  @Override
  public void patchItemOwnerNickname(PatchItemOwnerNicknameCommand command) {
    adapter.patchItemOwnerNickname(command, Instant.now(clock));
  }

  @Override
  public OrderSummaryHistorySnapshot getSummaryHistorySnapshotBySub(String sub) {
    return OrderSummaryHistorySnapshot.of(
        adapter.findSummaryBySub(sub).orElse(null),
        adapter.findRecentHistorySummariesBySub(sub, 6));
  }
}
