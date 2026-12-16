package com.memecommerce.order.app.cancel.policy;

import com.memecommerce.order.app.cancel.plan.CancelOrderPlan;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CancelOrderPolicyImplV1 implements CancelOrderPolicyV1 {

  @Override
  public CancelOrderPlan plan(CancelOrderRequest request, Order order) {
    if (!order.getTargetId().equals(request.getTargetId())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_REQUEST_ORDER_AND_PRODUCT);
    }

    OrderAssert.assertPrepareIdempotencyKey(order.getIdempotencyKey());
    OrderAssert.assertMatchedIdempotencyKey(order.getIdempotencyKey(), request.getIdempotencyKey());
    OrderAssert.assertPositiveQuantity(order.getQuantity());

    if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
      throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
    }

    OrderTerminationReason reason = OrderTerminationReason.fromCode(request.getReason());
    if (!OrderTerminationReason.exist(reason)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND_CANCEL_REASON);
    }

    CancelTxnCommand txn =
        CancelTxnCommand.of(
            request.getId(),
            request.getIdempotencyKey(),
            order.getVer(),
            order.getTargetId(),
            order.getQuantity(),
            request.getOrderedSub(),
            request.getReason(),
            request.getReasonCode());

    return CancelOrderPlan.from(txn);
  }
}
