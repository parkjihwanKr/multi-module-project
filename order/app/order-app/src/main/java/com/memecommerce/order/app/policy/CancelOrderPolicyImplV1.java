package com.memecommerce.order.app.policy;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CancelOrderPolicyImplV1 implements CancelOrderPolicyV1 {

  @Override
  public CancelOrderPlan plan(CancelOrderRequest cmd, Order order) {

    DomainAssert.requireNonNull("cmd", cmd);
    DomainAssert.requireNonNull("order", order);

    // 1) 기본 파라미터 검증(정책 관점)
    DomainAssert.requireNonBlank("orderedSub", cmd.getOrderedSub());
    DomainAssert.requireNonBlank("productId", cmd.getProductId());
    DomainAssert.requireNonBlank("orderId", cmd.getId());
    DomainAssert.requireNonBlank("idempotencyKey", cmd.getIdempotencyKey());
    DomainAssert.requireNonBlank("reason", cmd.getReason());

    if (cmd.getQuantity() <= 0)
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);

    // 2) 정책: PREPARE만 취소 허용 (PAID/SHIPPING은 환불 워크플로우)
    if (order.getStatus() != OrderStatus.PAYMENT_PENDING)
      throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);

    // 3) 취소 사유 유효성
    OrderTerminationReason reason = OrderTerminationReason.fromCode(cmd.getReason());
    if (!OrderTerminationReason.exist(reason))
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND_CANCEL_REASON);

    // 4) 트랜잭션 명세 조립
    CancelTxnCommand txn = CancelTxnCommand.of(
        cmd.getId(),
        cmd.getIdempotencyKey(),
        cmd.getProductId(),
        cmd.getQuantity(),
        cmd.getOrderedSub(),
        cmd.getReason(),
        cmd.getReasonCode()
    );

    return CancelOrderPlan.from(txn);
  }
}
