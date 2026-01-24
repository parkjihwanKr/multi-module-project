package com.memecommerce.order.port.export;

import com.memecommerce.order.port.export.snapshot.OrderSnapshot;

public interface OrderOutboundPortV1 {
  OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey);
}
