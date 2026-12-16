package com.memecommerce.order.port.refund.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;

public interface RefundOrderServiceV1 {
  Order refund(RefundSyncOrderCommand command);

  void requestReturnReview(RefundSyncOrderCommand command);

  ReturnRefundReview getReturnReview(String orderId);

  record ReturnRefundReview(String reasonCode, String idempotencyKey) {}
}
