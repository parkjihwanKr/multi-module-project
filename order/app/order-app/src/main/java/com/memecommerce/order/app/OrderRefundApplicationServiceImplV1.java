package com.memecommerce.order.app;

import com.memecommerce.order.port.app.OrderRefundApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.query.UpdatePaymentQuery;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderRefundApplicationServiceImplV1 implements OrderRefundApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final OrderCommandServiceV1 orderCommandService;

  @Override
  public RefundOrderResponse refundSync(RefundOrderRequest request) {
    userOutboundPort.validateUserOrThrow(request.getSub());

    PaymentSnapshot paymentSnapshot =
        paymentQueryOutboundPort.updateRefund(
            UpdatePaymentQuery.of(
                request.getOrderId(),
                request.getProductId(),
                request.getPaymentKey(),
                request.getIdempotencyKey()));

    orderCommandService.refundSync(
        RefundSyncOrderCommand.of(
            request.getSub(),
            request.getOrderId(),
            request.getProductId(),
            request.getIdempotencyKey(),
            request.getReasonCode(),
            request.getStatus()));

    return RefundOrderResponse.from();
  }
}
