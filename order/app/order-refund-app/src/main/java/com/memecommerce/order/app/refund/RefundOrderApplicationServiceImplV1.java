package com.memecommerce.order.app.refund;

import com.memecommerce.order.app.refund.policy.RefundOrderPolicyV1;
import com.memecommerce.order.contract.app.RefundOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.contract.usecase.response.RefundOrderResponse;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.order.port.refund.service.RefundOrderServiceV1;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundOrderApplicationServiceImplV1 implements RefundOrderApplicationServiceV1 {

  private final RefundOrderPolicyV1 policies;
  private final OrderQueryServiceV1 orderQueryService;
  private final RefundOrderServiceV1 refundOrderService;

  @Override
  public RefundOrderResponse refund(RefundOrderRequest request) {
    Order order = orderQueryService.getById(request.getOrderId());
    String refundIdempotencyKey =
        OrderAssert.normalizeRefundingIdempotencyKey(request.getIdempotencyKey());

    policies.plan(request, order);

    if (order.getStatus() == OrderStatus.REFUNDING || order.getStatus() == OrderStatus.REFUNDED) {
      OrderAssert.assertMatchedIdempotencyKey(
          order.getIdempotencyKey(), refundIdempotencyKey);
      return toResponse(order);
    }

    Order refundingOrder = refundOrderService.refund(
        RefundSyncOrderCommand.of(
            request.getSub(),
            order.getId(),
            order.getOrderType().getCode(),
            order.getTargetId(),
            order.getQuantity(),
            refundIdempotencyKey,
            order.getVer(),
            request.getReasonCode()));

    return toResponse(refundingOrder);
  }

  private RefundOrderResponse toResponse(Order order) {
    return RefundOrderResponse.of(
        order.getId(),
        order.getOrderType().getCode(),
        order.getTargetId(),
        order.getIdempotencyKey(),
        order.getStatus() == null ? null : order.getStatus().getCode());
  }
}
