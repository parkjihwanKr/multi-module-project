package com.memecommerce.order.port.export;

import com.memecommerce.order.port.usecase.snapshot.OrderSnapshot;
import com.memecommerce.order.port.usecase.snapshot.OrderSummaryHistorySnapshot;
import java.time.Instant;
import java.time.LocalDate;

public interface OrderQueryOutboundPortV1 {
  OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey);
  OrderSnapshot getById(String id);
  long countPaidByProductIdUntil(String productId, Instant paidUntil);
  long countPaidByProductIdOnDate(String productId, LocalDate aggregationDate);
  OrderSummaryHistorySnapshot getSummaryHistorySnapshotBySub(String sub);
}
