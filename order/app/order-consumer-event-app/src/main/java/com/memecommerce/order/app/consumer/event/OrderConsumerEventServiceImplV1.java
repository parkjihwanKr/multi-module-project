package com.memecommerce.order.app.consumer.event;

import com.memecommerce.emoji.entitlement.port.event.export.service.EmojiEntitlementEventOutboundPortV1;
import com.memecommerce.emoji.entitlement.port.event.export.service.usecase.command.CreateRefundingEmojiEntitlementOutboxCommand;
import com.memecommerce.inventory.port.event.export.command.CompensatePrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.RefundInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryEventOutboundPortV1;
import com.memecommere.memeemoji.entitlement.port.event.export.service.MemeEmojiEntitlementEventOutboundPortV1;
import com.memecommere.memeemoji.entitlement.port.event.export.usecase.command.CreateRefundingMemeEmojiEntitlementOutboxCommand;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerEventServiceV1;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerOutboxProcessorServiceV1;
import com.memecommerce.order.port.consumer.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.payment.port.event.export.usecase.command.RefundPaymentEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderConsumerEventServiceImplV1 implements OrderConsumerEventServiceV1 {
  private static final String ORDER_PREPARE_COMPENSATE = "ORDER_PREPARE_COMPENSATE";
  private static final String ORDER_INVENTORY_RELEASE = "INVENTORY_RELEASE";
  private static final String ORDER_PAYMENT_PENDING = "ORDER_PAYMENT_PENDING";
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

  private final OrderConsumerOutboxProcessorServiceV1 outboxProcessorService;
  private final InventoryEventOutboundPortV1 inventoryEventOutboundPort;
  private final InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort;
  private final PaymentEventOutboundPortV1 paymentEventOutboundPort;
  private final EmojiEntitlementEventOutboundPortV1 emojiEntitlementEventOutboundPort;
  private final MemeEmojiEntitlementEventOutboundPortV1 memeEmojiEntitlementEventOutboundPort;

  @Override
  public void consume(ConsumeOrderOutboxCommand cmd) {
    if (cmd == null || cmd.messages() == null || cmd.messages().isEmpty()) {
      return;
    }

    for (OrderOutboxConsumeCommandMessage message : cmd.messages()) {
      ConsumeOrderOutboxMessageResult messageResult =
          outboxProcessorService.convertToMessageResult(message);

      String outboxId = messageResult.getOutboxId();
      if (!outboxProcessorService.tryMarkProcessing(outboxId)) {
        continue;
      }

      try {
        consumeOrderOutbox(messageResult);
        outboxProcessorService.markDone(outboxId);
      } catch (RuntimeException ex) {
        outboxProcessorService.markFailed(outboxId, errorMessage(ex));
        throw ex;
      }
    }
  }

  private void consumeOrderOutbox(ConsumeOrderOutboxMessageResult messageResult) {
    String type = messageResult.getType();

    if (isPaymentConfirmed(type)) {
      outboxProcessorService.markStatusIfAwaitingPayment(
          messageResult.getOrderId(),
          requireNonBlank("nextStatus", messageResult.getNextStatus()));
      return;
    }

    if (isPaymentPending(type)) {
      outboxProcessorService.createPaymentPendingOrder(messageResult);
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
      emojiEntitlementEventOutboundPort.createRefundingOutbox(
          CreateRefundingEmojiEntitlementOutboxCommand.of(
              messageResult.getOrderId(),
              messageResult.getTargetId(),
              messageResult.getOrderedSub(),
              messageResult.getReasonCode(),
              idempotencyKey));
      return;
    }

    if (TARGET_TYPE_MEME_EMOJI.equals(targetType)) {
      memeEmojiEntitlementEventOutboundPort.createRefundingOutbox(
          CreateRefundingMemeEmojiEntitlementOutboxCommand.of(
              messageResult.getOrderId(),
              messageResult.getTargetId(),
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

  private boolean isPaymentConfirmed(String type) {
    return ORDER_PAYMENT_CONFIRMED.equals(type) || LEGACY_TYPE_STATUS_REQUESTED.equals(type);
  }

  private boolean isPaymentPending(String type) {
    return ORDER_PAYMENT_PENDING.equals(type);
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

  private String errorMessage(RuntimeException ex) {
    String message = ex.getMessage();
    return ex.getClass().getSimpleName()
        + (message == null || message.isBlank() ? "" : ": " + message);
  }
}
