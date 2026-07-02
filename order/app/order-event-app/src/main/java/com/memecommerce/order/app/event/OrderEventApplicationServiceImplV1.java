package com.memecommerce.order.app.event;

import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.usecase.command.RefundEmojiEntitlementCommand;
import com.memecommerce.inventory.port.event.export.command.CompensatePrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.RefundInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryEventOutboundPortV1;
import com.memecommerce.memeemoji.entitlement.export.MemeEmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.memeemoji.entitlement.usecase.command.RefundMemeEmojiEntitlementCommand;
import com.memecommerce.order.contract.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.contract.usecase.sqs.message.OrderOutboxConsumeRequestMessage;
import com.memecommerce.order.contract.usecase.sqs.record.OrderOutboxStreamRequestRecord;
import com.memecommerce.order.contract.usecase.sqs.request.ConsumeOrderOutboxRequest;
import com.memecommerce.order.contract.usecase.sqs.request.PublishOrderOutboxToQueueRequest;
import com.memecommerce.order.port.event.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.event.service.OrderPaymentConfirmedStatusServiceV1;
import com.memecommerce.order.port.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.event.usecase.message.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.event.usecase.record.OrderOutboxStreamRecord;
import com.memecommerce.order.port.event.usecase.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.payment.port.event.export.usecase.command.RefundPaymentEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderEventApplicationServiceImplV1 implements OrderEventApplicationServiceV1 {
  private static final String ORDER_PREPARE_COMPENSATE = "ORDER_PREPARE_COMPENSATE";
  private static final String ORDER_INVENTORY_RELEASE = "INVENTORY_RELEASE";
  private static final String ORDER_PAYMENT_CONFIRMED = "ORDER_PAYMENT_CONFIRMED";
  private static final String ORDER_CONFIRM_PAYMENT_FAILED = "ORDER_CONFIRM_PAYMENT_FAILED";
  private static final String ORDER_REFUND_REQUESTED = "ORDER_REFUND_REQUESTED";
  private static final String TARGET_TYPE_PRODUCT = "PRODUCT";
  private static final String TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String TARGET_TYPE_EMOJI = "EMOJI";
  private static final String TARGET_TYPE_MEME_EMOJI = "MEME_EMOJI";
  private static final String LEGACY_TYPE_PREPARE_COMPENSATE = "TYPE_PREPARE_COMPENSATE";
  private static final String LEGACY_TYPE_STATUS_REQUESTED = "TYPE_STATUS_REQUESTED";
  private static final String LEGACY_TYPE_CONFIRM_PAYMENT_FAILED = "TYPE_CONFIRM_PAYMENT_FAILED";
  private static final String LEGACY_TYPE_REFUND_REQUESTED = "TYPE_REFUND_REQUESTED";

  private final OrderOutboxProcessorServiceV1 orderOutboxProcessorService;
  private final InventoryEventOutboundPortV1 inventoryEventOutboundPort;
  private final InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort;
  private final PaymentEventOutboundPortV1 paymentEventOutboundPort;
  private final EmojiEntitlementCommandOutboundPortV1 emojiEntitlementCommandOutboundPort;
  private final MemeEmojiEntitlementCommandOutboundPortV1 memeEmojiEntitlementCommandOutboundPort;
  private final OrderPaymentConfirmedStatusServiceV1 paymentConfirmedStatusService;

  @Override
  public void publishToQueue(PublishOrderOutboxToQueueRequest request) {
    if (request == null || request.records() == null || request.records().isEmpty()) {
      return;
    }

    List<OrderOutboxStreamRecord> records =
        request.records().stream().map(this::toPortRecord).toList();

    orderOutboxProcessorService.publishToQueue(PublishOrderOutboxToQueueCommand.of(records));
  }

  @Override
  public void consume(ConsumeOrderOutboxRequest request) {
    if (request == null || request.messages() == null || request.messages().isEmpty()) {
      return;
    }

    for (OrderOutboxConsumeRequestMessage message : request.messages()) {
      ConsumeOrderOutboxMessageResult messageResult =
          orderOutboxProcessorService.convertToMessageResult(toPortMessage(message));

      String outboxId = messageResult.getOutboxId();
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
      paymentConfirmedStatusService.markStatusIfAwaitingPayment(
          messageResult.getOrderId(),
          requireNonBlank("nextStatus", messageResult.getNextStatus()));
      return;
    }

    if (isConfirmPaymentFailed(type) || isPrepareCompensate(type) || isInventoryRelease(type)) {
      long reservedQty = valueOrZero(messageResult.getReservedQty());
      inventoryEventOutboundPort.compensatePrepare(
          CompensatePrepareInventoryEventCommand.of(
              messageResult.getOrderId(),
              messageResult.getTargetId(),
              messageResult.getOrderedSub(),
              messageResult.getIdempotencyKey(),
              reservedQty,
              messageResult.getInventoryAction(),
              messageResult.getAppliedDelta(),
              messageResult.isInvRollbackFailed(),
              messageResult.isHoldRollbackFailed()));
      inventoryReservationEventOutboundPort.release(
          ReleaseInventoryReservationEventCommand.of(
              messageResult.getOrderId(),
              messageResult.getTargetId(),
              messageResult.getOrderedSub(),
              messageResult.getIdempotencyKey(),
              reservedQty));
      return;
    }

    if (isRefundRequested(type)) {
      String idempotencyKey = messageResult.getIdempotencyKey();
      paymentEventOutboundPort.refund(
          RefundPaymentEventCommand.of(
              messageResult.getOrderId(),
              messageResult.getTargetId(),
              idempotencyKey,
              messageResult.getOrderedSub(),
              messageResult.getReasonCode()));
      publishTargetRefunding(messageResult, idempotencyKey);
      return;
    }

    throw new IllegalArgumentException("Unsupported order outbox type: " + type);
  }

  private void publishTargetRefunding(
      ConsumeOrderOutboxMessageResult messageResult, String idempotencyKey) {
    String targetType = requireNonBlank("targetType", messageResult.getTargetType());
    if (TARGET_TYPE_PRODUCT.equals(targetType)) {
      inventoryEventOutboundPort.refund(
          RefundInventoryEventCommand.of(
              messageResult.getOrderId(),
              messageResult.getTargetId(),
              idempotencyKey,
              positiveOrThrow("reservedQty", messageResult.getReservedQty())));
      return;
    }

    if (TARGET_TYPE_EMOJI.equals(targetType)) {
      emojiEntitlementCommandOutboundPort.markRefunding(
          RefundEmojiEntitlementCommand.of(
              messageResult.getOrderId(),
              messageResult.getOrderedSub(),
              messageResult.getReasonCode(),
              idempotencyKey));
      return;
    }

    if (TARGET_TYPE_MEME_EMOJI.equals(targetType)) {
      memeEmojiEntitlementCommandOutboundPort.markRefunding(
          RefundMemeEmojiEntitlementCommand.of(
              messageResult.getOrderId(),
              messageResult.getOrderedSub(),
              messageResult.getReasonCode(),
              idempotencyKey));
      return;
    }

    if (TARGET_TYPE_PROMOTION.equals(targetType)) {
      return;
    }

    throw new IllegalArgumentException("Unsupported refund targetType: " + targetType);
  }

  private OrderOutboxStreamRecord toPortRecord(OrderOutboxStreamRequestRecord record) {
    return OrderOutboxStreamRecord.of(
        record.id(),
        record.orderId(),
        record.type(),
        record.status(),
        record.payload(),
        record.createdAt());
  }

  private OrderOutboxConsumeMessage toPortMessage(OrderOutboxConsumeRequestMessage message) {
    return new OrderOutboxConsumeMessage(
        message.messageId(), message.receiptHandle(), message.rawBody(), message.envelope());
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

  private boolean isInventoryRelease(String type) {
    return ORDER_INVENTORY_RELEASE.equals(type);
  }

  private boolean isRefundRequested(String type) {
    return ORDER_REFUND_REQUESTED.equals(type) || LEGACY_TYPE_REFUND_REQUESTED.equals(type);
  }

  private long positiveOrThrow(String fieldName, Long value) {
    if (value == null || value <= 0L) {
      throw new IllegalArgumentException(fieldName + " must be positive");
    }
    return value;
  }

  private long valueOrZero(Long value) {
    return value == null ? 0L : value;
  }

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  private static final class UnsupportedInventoryReservationEventOutboundPort
      implements InventoryReservationEventOutboundPortV1 {}
}
