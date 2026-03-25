package com.memecommerce.order.port.export;

import com.memecommerce.order.port.snapshot.OrderSnapshot;

public interface OrderCommandOutboundPortV1 {
  OrderSnapshot updateStatus(String orderId);
}
