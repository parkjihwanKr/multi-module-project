package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.DeleteRestoreOrderRequest;

public interface DeleteOrderApplicationServiceV1 {
  void softDeleteOrRestore(DeleteRestoreOrderRequest request);
}
