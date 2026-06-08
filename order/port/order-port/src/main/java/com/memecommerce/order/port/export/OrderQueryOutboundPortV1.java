package com.memecommerce.order.port.export;

import com.memecommerce.order.port.snapshot.OrderSnapshot;
import java.time.Instant;

public interface OrderQueryOutboundPortV1 {
  OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey);
  OrderSnapshot getById(String id);
  long countPaidByProductIdUntil(String productId, Instant paidUntil);
}
