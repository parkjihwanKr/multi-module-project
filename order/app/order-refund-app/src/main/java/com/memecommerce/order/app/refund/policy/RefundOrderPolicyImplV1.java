package com.memecommerce.order.app.refund.policy;

import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

public class RefundOrderPolicyImplV1 implements RefundOrderPolicyV1 {

  public static boolean requiresReturnReview(Order order) {
    return order.isPhysicalProductOrder()
        && (order.getStatus() == OrderStatus.SHIPPING || order.getStatus() == OrderStatus.COMPLETED);
  }

  @Override
  public void plan(RefundOrderRequest request, Order order) {
    if (!order.getOrderedSub().equals(request.getSub()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);

    if (!(order.getLines().isEmpty() ? order.getTargetId() : order.getId())
        .equals(request.getTargetId()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_REQUEST_ORDER_AND_PRODUCT);

    if (!order.getOrderType().getCode().equals(request.getTargetType()))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_REQUEST_ORDER_AND_PRODUCT);

    if (!OrderStatus.isAllowedRefundStatus(order.getStatus().getCode())
        && !requiresReturnReview(order)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
    }
  }
}
