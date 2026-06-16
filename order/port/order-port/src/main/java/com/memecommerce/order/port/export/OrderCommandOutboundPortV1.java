package com.memecommerce.order.port.export;

import com.memecommerce.order.port.usecase.snapshot.OrderSnapshot;

public interface OrderCommandOutboundPortV1 {
  OrderSnapshot markPaid(String orderId);
}
