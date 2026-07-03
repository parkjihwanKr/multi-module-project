package com.memecommerce.order.contract.app;

public interface OrderCompensateApplicationServiceV1 {
  void compensateCartCheckoutFailure(Object command);
}
