package com.memecommerce.order.app.policy;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
/** 痍⑥냼 ?붿껌??寃利앺븯怨?痍⑥냼 ?몃옖??뀡 紐낆꽭瑜?留뚮뱺?? */
public class CancelOrderPolicyImplV1 implements CancelOrderPolicyV1 {

  @Override
  public CancelOrderPlan plan(CancelOrderRequest cmd, Order order) {

    DomainAssert.requireNonNull("cmd", cmd);
    DomainAssert.requireNonNull("order", order);

    DomainAssert.requireNonBlank("orderedSub", cmd.getOrderedSub());
    DomainAssert.requireNonBlank("productId", cmd.getProductId());
    DomainAssert.requireNonBlank("orderId", cmd.getId());
    DomainAssert.requireNonBlank("idempotencyKey", cmd.getIdempotencyKey());
    DomainAssert.requireNonBlank("reason", cmd.getReason());

    if (!order.getProductId().equals(cmd.getProductId())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_REQUEST_ORDER_AND_PRODUCT);
    }

    OrderAssert.assertPositiveQuantity(order.getQuantity());

    if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
      throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
    }

    OrderTerminationReason reason = OrderTerminationReason.fromCode(cmd.getReason());
    if (!OrderTerminationReason.exist(reason)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND_CANCEL_REASON);
    }

    CancelTxnCommand txn = CancelTxnCommand.of(
        cmd.getId(),
        cmd.getIdempotencyKey(),
        order.getProductId(),
        order.getQuantity(),
        cmd.getOrderedSub(),
        cmd.getReason(),
        cmd.getReasonCode()
    );

    return CancelOrderPlan.from(txn);
  }
}
