package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import com.memecommerce.order.app.support.OrderConfirmedPaymentCompletionService;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentRefundOutboundPortV1;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.UpdateRefundPaymentCommand;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderEventApplicationServiceImplV1 implements OrderEventApplicationServiceV1 {
  private static final String ORDER_PREPARE_COMPENSATE = "ORDER_PREPARE_COMPENSATE";
  private static final String ORDER_PAYMENT_CONFIRMED = "ORDER_PAYMENT_CONFIRMED";
  private static final String ORDER_CONFIRM_PAYMENT_FAILED = "ORDER_CONFIRM_PAYMENT_FAILED";
  private static final String LEGACY_TYPE_PREPARE_COMPENSATE = "TYPE_PREPARE_COMPENSATE";
  private static final String LEGACY_TYPE_STATUS_REQUESTED = "TYPE_STATUS_REQUESTED";
  private static final String LEGACY_TYPE_CONFIRM_PAYMENT_FAILED = "TYPE_CONFIRM_PAYMENT_FAILED";
  private static final Duration HOLD_TTL = Duration.ofMinutes(15);

  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;
  private final OrderOutboxProcessorServiceV1 orderOutboxProcessorService;
  private final RefundOrderOutboxProcessorServiceV1 refundOutboxProcessorService;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final OrderConfirmedPaymentCompletionService confirmedPaymentCompletionService;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final PaymentRefundOutboundPortV1 paymentRefundOutboundPort;

  @Override
  public void publishToQueue(PublishOrderOutboxToQueueCommand cmd) {
    orderOutboxProcessorService.publishToQueue(cmd);
  }

  @Override
  public void consume(ConsumeOrderOutboxRequest request) {
    for (var message : request.messages()) {
      ConsumeOrderOutboxMessageResult messageResult =
          orderOutboxProcessorService.convertToMessageResult(message);

      final String outboxId = messageResult.getOutboxId();
      if (!orderOutboxProcessorService.tryMarkProcessing(outboxId)) {
        continue;
      }

      try {
        consumeOrderOutbox(messageResult);
        orderOutboxProcessorService.markDone(outboxId);
      } catch (Exception ex) {
        orderOutboxProcessorService.markFailed(
            outboxId, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        throw ex;
      }
    }
  }

  private void consumeOrderOutbox(ConsumeOrderOutboxMessageResult messageResult) {
    String type = messageResult.getType();
    if (isPaymentConfirmed(type)) {
      confirmedPaymentCompletionService.complete(messageResult.getOrderId());
      return;
    }

    if (isConfirmPaymentFailed(type)) {
      compensateConfirmPaymentFailure(messageResult);
      return;
    }

    if (isPrepareCompensate(type)) {
      compensatePrepareOutbox(messageResult);
      return;
    }

    throw new IllegalArgumentException("Unsupported order outbox type: " + type);
  }

  private boolean isPaymentConfirmed(String type) {
    return ORDER_PAYMENT_CONFIRMED.equals(type) || LEGACY_TYPE_STATUS_REQUESTED.equals(type);
  }

  private boolean isConfirmPaymentFailed(String type) {
    return ORDER_CONFIRM_PAYMENT_FAILED.equals(type)
        || LEGACY_TYPE_CONFIRM_PAYMENT_FAILED.equals(type);
  }

  private boolean isPrepareCompensate(String type) {
    return ORDER_PREPARE_COMPENSATE.equals(type) || LEGACY_TYPE_PREPARE_COMPENSATE.equals(type);
  }

  private void compensateConfirmPaymentFailure(ConsumeOrderOutboxMessageResult messageResult) {
    Order order = orderQueryService.getById(messageResult.getOrderId());
    if (order.getStatus() == OrderStatus.PAID) {
      throw new IllegalStateException("paid order cannot be handled as confirm-payment failure");
    }

    if (order.getStatus() != OrderStatus.CANCELLED) {
      OrderTerminationReason reason = OrderTerminationReason.PAYMENT_FAILED;
      order =
          orderCommandService.cancel(
              CancelTxnCommand.of(
                  order.getId(),
                  order.getIdempotencyKey(),
                  order.getTargetId(),
                  order.getQuantity(),
                  order.getOrderedSub(),
                  reason.getDisplay(),
                  reason.getCode()));
    }

    releasePaymentFailureResources(order);
  }

  private void releasePaymentFailureResources(Order order) {
    inventoryReservationCommandOutboundPort.release(
        HoldInventoryReservationCommand.of(
            order.getId(),
            order.getId(),
            order.getTargetId(),
            order.getQuantity(),
            HOLD_TTL,
            order.getOrderedSub(),
            order.getIdempotencyKey()));

    inventoryCommandOutboundPort.release(order.getTargetId(), order.getQuantity());
  }

  private void compensatePrepareOutbox(ConsumeOrderOutboxMessageResult messageResult) {
    if (messageResult.isHoldRollbackFailed()) {
      inventoryReservationCommandOutboundPort.release(
          HoldInventoryReservationCommand.of(
              messageResult.getOrderId(),
              messageResult.getOrderId(),
              messageResult.getProductId(),
              messageResult.getReservedQty(),
              HOLD_TTL,
              messageResult.getOrderedSub(),
              messageResult.getIdempotencyKey()));
    }

    if (!messageResult.isInvRollbackFailed()) {
      return;
    }

    long delta = Math.abs(messageResult.getAppliedDelta());
    if (delta == 0L) {
      throw new IllegalArgumentException("appliedDelta missing for inventory rollback");
    }

    if ("INCREASE_RESERVED".equals(messageResult.getInventoryAction())) {
      inventoryCommandOutboundPort.release(messageResult.getProductId(), delta);
      return;
    }

    if ("DECREASE_RESERVED".equals(messageResult.getInventoryAction())) {
      inventoryCommandOutboundPort.reserved(
          ReserveInventoryCommand.of(messageResult.getProductId(), delta));
      return;
    }

    throw new IllegalArgumentException(
        "Unsupported inventoryAction: " + messageResult.getInventoryAction());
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
            paymentQueryOutboundPort.getRefundSnapshot(GetPaymentQuery.of(orderId, productId, null));
        paymentCommandOutboundPort.updateRefund(
            UpdateRefundPaymentCommand.of(
                orderId,
                productId,
                refundPaymentSnapshot.getVer(),
                refundPaymentSnapshot.getPaymentKey(),
                refundIdemKey));
        refundPaymentSnapshot =
            paymentQueryOutboundPort.getRefundSnapshot(GetPaymentQuery.of(orderId, productId, null));

        paymentRefundOutboundPort.refund(
            RefundPaymentCommand.from(
                refundPaymentSnapshot, order.getCancelReason().getDisplay()));

        inventoryCommandOutboundPort.restock(
            RestockInventoryCommand.of(productId, order.getQuantity(), refundIdemKey));

        refundOutboxProcessorService.markDone(orderId, refundIdemKey, outboxId);
      } catch (Exception ex) {
        refundOutboxProcessorService.markFailed(
            outboxId, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        throw ex;
      }
    }
  }
}
