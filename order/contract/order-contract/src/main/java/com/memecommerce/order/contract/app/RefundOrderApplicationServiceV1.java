package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.contract.usecase.response.RefundOrderResponse;

public interface RefundOrderApplicationServiceV1 {
  RefundOrderResponse refund(RefundOrderRequest request);

  record ReturnRefundReviewView(String orderId, String reasonCode, String paidAmount) {}

  default ReturnRefundReviewView getReturnRefundReview(String orderId) {
    throw new UnsupportedOperationException();
  }

  default RefundOrderResponse approveReturnRefund(String orderId, long returnShippingCost, String evidence) {
    throw new UnsupportedOperationException();
  }
}
