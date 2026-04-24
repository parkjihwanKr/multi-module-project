package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;

public interface OrderDeleteRestoreApplicationServiceV1 {
  void softDeleteOrRestore(DeleteRestoreOrderRequest request);
}
