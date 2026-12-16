package com.memecommerce.order.port.export.service;

import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummaryHistorySnapshot;
import com.memecommerce.order.port.export.usecase.command.CompleteRefundOrderCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentPaymentPendingOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutRefundRequestedOrderOutboxCommand;
import java.time.Instant;
import java.time.LocalDate;

public interface OrderOutboundPortV1 {
  void putPaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command);

  void putPaymentPendingOutbox(PutPaymentPaymentPendingOrderOutboxCommand command);

  OrderSnapshot putRefundRequestedOutbox(PutRefundRequestedOrderOutboxCommand command);

  void completeRefund(CompleteRefundOrderCommand command);

  OrderSnapshot getById(String id);

  void claimLinePayment(
      String id, String sub, String key, String paymentKey, String provider, String currency);

  void completeLinePayment(String id, String key);

  void failLinePayment(String id, String key);

  boolean hasPurchasedCatalogItem(String orderedSub, String targetItemId, String currentOrderId);

  long countPaidByTargetIdUntil(String productId, Instant paidUntil);

  long countPaidByTargetIdOnDate(String productId, LocalDate aggregationDate);

  OrderSummaryHistorySnapshot getSummaryHistorySnapshotBySub(String sub);
}
