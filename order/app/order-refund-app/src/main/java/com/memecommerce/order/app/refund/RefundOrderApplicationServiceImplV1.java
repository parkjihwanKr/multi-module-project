package com.memecommerce.order.app.refund;

import com.memecommerce.order.app.refund.policy.RefundOrderPolicyV1;
import com.memecommerce.order.app.refund.policy.RefundOrderPolicyImplV1;
import com.memecommerce.order.domain.exception.OrderCustomException;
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

  private final RefundOrderPolicyV1 policy;
  private final OrderQueryServiceV1 queryService;
  private final RefundOrderServiceV1 refundService;

  @Override
  public RefundOrderResponse refund(RefundOrderRequest request) {
    Order order = queryService.getById(request.getOrderId());
    if (!order.getOrderedSub().equals(request.getSub()))
      throw OrderCustomException.invalidArgument("주문자만 환불을 요청할 수 있습니다.");
    String refundIdempotencyKey =
        OrderAssert.normalizeRefundingIdempotencyKey(request.getIdempotencyKey());

    if (order.getStatus() == OrderStatus.REFUNDING || order.getStatus() == OrderStatus.REFUNDED) {
      OrderAssert.assertMatchedIdempotencyKey(order.getIdempotencyKey(), refundIdempotencyKey);
      return toResponse(order);
    }

    policy.plan(request, order);

    var command = RefundSyncOrderCommand.of(
        request.getSub(), order.getId(), order.getOrderType().getCode(),
        order.getLines().isEmpty() ? order.getTargetId() : order.getId(),
        order.getQuantity(), refundIdempotencyKey, order.getVer(), request.getReasonCode());
    if (RefundOrderPolicyImplV1.requiresReturnReview(order)) {
      refundService.requestReturnReview(command);
      return RefundOrderResponse.builder()
          .orderId(order.getId())
          .targetType(command.getTargetType())
          .targetId(command.getTargetId())
          .idempotencyKey(refundIdempotencyKey)
          .status(order.getStatus().getCode())
          .reviewPending(true)
          .build();
    }
    return toResponse(refundService.refund(command));
  }

  @Override
  public ReturnRefundReviewView getReturnRefundReview(String orderId) {
    var order = queryService.getById(orderId);
    var review = refundService.getReturnReview(orderId);
    return new ReturnRefundReviewView(orderId, review.reasonCode(), order.getTotalPrice().toPlainString());
  }

  @Override
  public RefundOrderResponse approveReturnRefund(String orderId, long returnShippingCost, String evidence) {
    var order = queryService.getById(orderId);
    if (order.getStatus() == OrderStatus.REFUNDING || order.getStatus() == OrderStatus.REFUNDED)
      return toResponse(order);
    if (!RefundOrderPolicyImplV1.requiresReturnReview(order))
      throw OrderCustomException.invalidArgument("배송 후 환불 심사 대상 주문이 아닙니다.");

    var review = refundService.getReturnReview(orderId);
    long amount = order.getTotalPrice().longValueExact();
    if (returnShippingCost < 0 || returnShippingCost >= amount
        || (returnShippingCost > 0 && (!"CHANGE_MIND".equals(review.reasonCode())
            || evidence == null || evidence.isBlank())))
      throw OrderCustomException.invalidArgument("확인된 단순변심 반환 비용만 공제할 수 있습니다.");

    var command = RefundSyncOrderCommand.builder()
        .sub(order.getOrderedSub()).orderId(orderId).targetType(order.getOrderType().getCode())
        .targetId(order.getLines().isEmpty() ? order.getTargetId() : orderId)
        .quantity(order.getQuantity()).idempotencyKey(review.idempotencyKey())
        .expectedVer(order.getVer()).reasonCode(review.reasonCode())
        .refundAmount(amount - returnShippingCost).returnShippingCost(returnShippingCost)
        .returnCostEvidence(evidence).build();
    return toResponse(refundService.refund(command));
  }

  private RefundOrderResponse toResponse(Order order) {
    return RefundOrderResponse.of(
        order.getId(),
        order.getOrderType().getCode(),
        order.getLines().isEmpty() ? order.getTargetId() : order.getId(),
        order.getIdempotencyKey(),
        order.getStatus() == null ? null : order.getStatus().getCode());
  }
}
