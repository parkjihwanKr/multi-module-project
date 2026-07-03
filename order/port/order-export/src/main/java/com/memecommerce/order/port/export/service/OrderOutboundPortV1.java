package com.memecommerce.order.port.export.service;

import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.export.snapshot.OrderSummaryHistorySnapshot;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import java.time.Instant;
import java.time.LocalDate;

public interface OrderOutboundPortV1 {
  void putPaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command);
  OrderSnapshot getById(String id);
  long countPaidByProductIdUntil(String productId, Instant paidUntil);
  long countPaidByProductIdOnDate(String productId, LocalDate aggregationDate);
  OrderSummaryHistorySnapshot getSummaryHistorySnapshotBySub(String sub);
}
