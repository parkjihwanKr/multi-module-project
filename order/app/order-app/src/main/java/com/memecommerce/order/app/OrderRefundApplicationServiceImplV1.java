package com.memecommerce.order.app;

import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.app.OrderRefundApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.UpdateRefundPaymentCommand;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderRefundApplicationServiceImplV1 implements OrderRefundApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;

  @Override
  public RefundOrderResponse refundSync(RefundOrderRequest request) {
    // 1) 사용자 검증 및 조회
    userOutboundPort.validateUserOrThrow(request.getSub());

    // 2) 주문 소유자, 상품, 상태 검증
    Order order = orderQueryService.getById(request.getOrderId());
    validateRequestMatchesOrder(request, order);

    // 3) 환불 진행 중/완료 상태의 재시도는 같은 멱등키일 때만 남은 후처리
    PaymentSnapshot paymentSnapshot = paymentQueryOutboundPort.get(
        GetPaymentQuery.of(order.getId(), order.getProductId(), request.getPaymentKey()));
    if (order.getStatus() == OrderStatus.REFUNDING || order.getStatus() == OrderStatus.REFUNDED) {
      OrderAssert.assertMatchedIdempotencyKey(order.getIdempotencyKey(), request.getIdempotencyKey());
      markPaymentRefunding(request, order, paymentSnapshot.getVer());
      return RefundOrderResponse.from(order);
    }

    // 4) 신규 환불 요청은 결제 완료 또는 배송 중 주문만 환불 진행 상태로 전환
    if (!OrderStatus.isAllowedRefundStatus(order.getStatus().getCode())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
    }

    // 5) 결제 후처리가 실패해도 재시도할 수 있도록 주문 환불 요청
    orderCommandService.refund(
        RefundSyncOrderCommand.of(
            request.getSub(),
            order.getId(),
            order.getProductId(),
            request.getIdempotencyKey(),
            order.getVer(),
            request.getReasonCode()));

    // 6) 주문 조회 및 OUTBOX 후속 처리
    Order refundingOrder = orderQueryService.getById(order.getId());
    markPaymentRefunding(request, order, paymentSnapshot.getVer());

    // 7) 최종 응답
    return RefundOrderResponse.from(refundingOrder);
  }

  private void validateRequestMatchesOrder(RefundOrderRequest request, Order order) {
    if (!order.getOrderedSub().equals(request.getSub())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    }
    if (!order.getProductId().equals(request.getProductId())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_REQUEST_ORDER_AND_PRODUCT);
    }
  }

  private void markPaymentRefunding(RefundOrderRequest request, Order order, long paymentExpectVer) {
    paymentCommandOutboundPort.updateRefund(
        UpdateRefundPaymentCommand.of(
            order.getId(),
            order.getProductId(),
            paymentExpectVer,
            request.getPaymentKey(),
            request.getIdempotencyKey()));
  }
}
