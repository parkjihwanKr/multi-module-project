package com.memecommerce.order.contract.app;

public interface OrderCompensateApplicationServiceV1 {
  void compensatePrepareFailure(Object command);
  void compensateCartCheckoutFailure(Object command);
  void confirmFailure(Object command);
}
