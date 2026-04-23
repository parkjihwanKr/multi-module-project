package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.ConfirmInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
/** 주문 아웃박스 이벤트를 해석하고 후속 외부 작업을 실행한다. */
public class OrderEventApplicationServiceImplV1 implements OrderEventApplicationServiceV1 {
  private final OrderQueryServiceV1 orderQueryService;
  private final OrderOutboxProcessorServiceV1 orderOutboxProcessorService;
  private final RefundOrderOutboxProcessorServiceV1 refundOutboxProcessorService;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;

  @Override
  public void consume(ConsumeOrderOutboxRequest request) {
    for (var message : request.messages()) {
      ConsumeOrderOutboxMessageResult messageResult =
          orderOutboxProcessorService.convertToMessageResult(message);

      final String outboxId = messageResult.getOutboxId();
      final String orderId = messageResult.getOrderId();
      final String productId = messageResult.getProductId();

      if (!orderOutboxProcessorService.tryMarkProcessing(outboxId)) {
        continue;
      }

      Order order = orderQueryService.getRefundingOrderById(orderId);
      final String refundIdemKey = order.getIdempotencyKey();

      RefundPaymentSnapshot refundPaymentSnapshot =
          paymentQueryOutboundPort.find(GetPaymentQuery.of(orderId, productId, null));
      PaymentSnapshot pgPaymentSnapshot =
          paymentCommandOutboundPort.refund(
              RefundPaymentCommand.from(
                  refundPaymentSnapshot, order.getCancelReason().getDisplay()));

      final Long productQty = order.getQuantity();
      InventoryReservationSnapshot inventoryReservationSnapshot =
          inventoryReservationCommandOutboundPort.confirm(
              ConfirmInventoryReservationCommand.of(productId, orderId, productQty, refundIdemKey));

      InventorySnapshot inventorySnapshot =
          inventoryCommandOutboundPort.consume(productId, order.getQuantity());
    }
  }

  @Override
  public void consumeRefund(ConsumeOrderOutboxRequest request) {
    for (var message : request.messages()) {
      ConsumeOrderOutboxMessageResult messageResult =
          refundOutboxProcessorService.convertToMessageResult(message);

      final String outboxId = messageResult.getOutboxId();
      final String orderId = messageResult.getOrderId();
      final String productId = messageResult.getProductId();

      if (!refundOutboxProcessorService.tryMarkProcessing(outboxId)) {
        continue;
      }

      try {
        Order order = orderQueryService.getRefundingOrderById(orderId);
        final String refundIdemKey = order.getIdempotencyKey();

        RefundPaymentSnapshot refundPaymentSnapshot =
            paymentQueryOutboundPort.find(GetPaymentQuery.of(orderId, productId, null));

        PaymentSnapshot pgPaymentSnapshot =
            paymentCommandOutboundPort.refund(
                RefundPaymentCommand.from(
                    refundPaymentSnapshot, order.getCancelReason().getDisplay()));

        final Long productQty = order.getQuantity();
        InventoryReservationSnapshot reservationSnapshot =
            inventoryReservationCommandOutboundPort.confirm(
                ConfirmInventoryReservationCommand.of(productId, orderId, productQty, refundIdemKey));

        InventorySnapshot inventorySnapshot =
            inventoryCommandOutboundPort.consume(productId, order.getQuantity());

        refundOutboxProcessorService.markDone(orderId, refundIdemKey, outboxId);

      } catch (Exception ex) {
        refundOutboxProcessorService.markFailed(
            outboxId, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        throw ex;
      }
    }
  }
}
