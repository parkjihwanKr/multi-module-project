package com.memecommerce.order.port.export;

import com.memecommerce.order.port.snapshot.OrderSnapshot;

public interface OrderQueryOutboundPortV1 {
  OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey);
  OrderSnapshot updateStatus(String orderId);
}
