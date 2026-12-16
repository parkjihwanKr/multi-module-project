package com.memecommerce.order.app.consumer.event;

import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.MarkRefundingEmojiItemEntitlementCommand;
import com.memecommerce.inventory.port.event.export.command.CompensatePrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.RefundInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.consumer.event.outbound.PaymentReconciliationOutboundPortV1;
import com.memecommerce.order.port.consumer.event.outbound.PaymentReconciliationSnapshot;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerEventServiceV1;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerOutboxProcessorServiceV1;
import com.memecommerce.order.port.consumer.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.payment.port.event.export.usecase.command.RefundPaymentEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;

public class OrderConsumerEventServiceImplV1 implements OrderConsumerEventServiceV1 {
  private static final String ORDER_PREPARE_COMPENSATE = "ORDER_PREPARE_COMPENSATE";
  private static final String ORDER_INVENTORY_RELEASE = "INVENTORY_RELEASE";
  private static final String ORDER_PAYMENT_PENDING = "ORDER_PAYMENT_PENDING";
  private static final String ORDER_PAYMENT_CONFIRMED = "ORDER_PAYMENT_CONFIRMED";
  private static final String ORDER_CONFIRM_PAYMENT_FAILED = "ORDER_CONFIRM_PAYMENT_FAILED";
  private static final String ORDER_REFUND_REQUESTED = "ORDER_REFUND_REQUESTED";
  private static final String TARGET_TYPE_PRODUCT = "PRODUCT";
  private static final String TARGET_TYPE_PROMOTION = "PROMOTION";
  private static final String TARGET_TYPE_PROMOTION_REGISTRATION = "PROMOTION_REGISTRATION";
  private static final String TARGET_TYPE_EMOJI = "EMOJI";
  private static final String TARGET_TYPE_MEME_EMOJI = "MEME_EMOJI";
  private static final String LEGACY_TYPE_PREPARE_COMPENSATE = "TYPE_PREPARE_COMPENSATE";
  private static final String LEGACY_TYPE_STATUS_REQUESTED = "TYPE_STATUS_REQUESTED";
  private static final String LEGACY_TYPE_CONFIRM_PAYMENT_FAILED = "TYPE_CONFIRM_PAYMENT_FAILED";
  private static final String LEGACY_TYPE_REFUND_REQUESTED = "TYPE_REFUND_REQUESTED";

  private final OrderConsumerOutboxProcessorServiceV1 outboxProcessorService;
  private final InventoryOutboxOutboundPortV1 inventoryOutboxOutboundPort;
  private final InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort;
  private final PaymentEventOutboundPortV1 paymentEventOutboundPort;
  private final EmojiItemEntitlementCommandOutboundPortV1 emojiItemEntitlementCommandOutboundPort;
  private final OrderOutboundPortV1 orderOutboundPort;
  private final PaymentReconciliationOutboundPortV1 paymentReconciliationOutboundPort;

  public OrderConsumerEventServiceImplV1(
      OrderConsumerOutboxProcessorServiceV1 outboxProcessorService,
      InventoryOutboxOutboundPortV1 inventoryOutboxOutboundPort,
      InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort,
      PaymentEventOutboundPortV1 paymentEventOutboundPort,
      EmojiItemEntitlementCommandOutboundPortV1 emojiItemEntitlementCommandOutboundPort) {
    this(
        outboxProcessorService,
        inventoryOutboxOutboundPort,
        inventoryReservationEventOutboundPort,
        paymentEventOutboundPort,
        emojiItemEntitlementCommandOutboundPort,
        null,
        null);
  }

  public OrderConsumerEventServiceImplV1(
      OrderConsumerOutboxProcessorServiceV1 outboxProcessorService,
      InventoryOutboxOutboundPortV1 inventoryOutboxOutboundPort,
      InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort,
      PaymentEventOutboundPortV1 paymentEventOutboundPort,
      EmojiItemEntitlementCommandOutboundPortV1 emojiItemEntitlementCommandOutboundPort,
      OrderOutboundPortV1 orderOutboundPort,
      PaymentReconciliationOutboundPortV1 paymentReconciliationOutboundPort) {
    this.outboxProcessorService = outboxProcessorService;
    this.inventoryOutboxOutboundPort = inventoryOutboxOutboundPort;
    this.inventoryReservationEventOutboundPort = inventoryReservationEventOutboundPort;
    this.paymentEventOutboundPort = paymentEventOutboundPort;
    this.emojiItemEntitlementCommandOutboundPort = emojiItemEntitlementCommandOutboundPort;
    this.orderOutboundPort = orderOutboundPort;
    this.paymentReconciliationOutboundPort = paymentReconciliationOutboundPort;
  }

  @Override
  public void consume(ConsumeOrderOutboxCommand cmd) {
    if (cmd == null || cmd.messages() == null || cmd.messages().isEmpty()) {
      return;
    }

    for (OrderOutboxConsumeCommandMessage message : cmd.messages()) {
      ConsumeOrderOutboxMessageResult messageResult =
          outboxProcessorService.convertToMessageResult(message);

      String outboxId = messageResult.getOutboxId();
      if ("ORDER_EXPIRE".equals(messageResult.getType())) {
        expireLineOrder(messageResult.getOrderId());
        outboxProcessorService.markExpiryDone(outboxId);
        continue;
      }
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

  private void expireLineOrder(String orderId) {
    OrderSnapshot order = orderOutboundPort.getById(orderId);
    if ("PAYMENT_PENDING".equals(order.getStatus())) {
      outboxProcessorService.expireLineOrder(orderId);
      return;
    }
    if (!"PAYMENT_CONFIRMING".equals(order.getStatus())) return;

    PaymentReconciliationSnapshot payment =
        paymentReconciliationOutboundPort
            .lookup(
                requireNonBlank("confirmProvider", order.getConfirmProvider()),
                requireNonBlank("confirmPaymentKey", order.getConfirmPaymentKey()))
            .orElseThrow(() -> OrderCustomException.operationFailed("결제 승인 결과가 아직 확인되지 않았습니다."));
    if (!orderId.equals(payment.orderId())
        || !order.getConfirmPaymentKey().equals(payment.paymentKey()))
      throw OrderCustomException.operationFailed("PG 결제 주문 정보가 일치하지 않습니다.");
    if ("DONE".equals(payment.status())) {
      long amount = order.getTotalPrice().longValueExact();
      if (!Long.valueOf(amount).equals(payment.amount())
          || !order.getConfirmCurrency().equals(payment.currency()))
        throw OrderCustomException.operationFailed("PG 결제 금액 또는 통화가 일치하지 않습니다.");
      paymentReconciliationOutboundPort.confirm(
          orderId, requireNonBlank("confirmKey", order.getConfirmKey()),
          order.getConfirmProvider(), amount, payment);
      return;
    }
    if ("ABORTED".equals(payment.status())) {
      orderOutboundPort.failLinePayment(
          orderId, requireNonBlank("confirmKey", order.getConfirmKey()));
      return;
    }
    throw OrderCustomException.operationFailed("PG 결제가 아직 완료되지 않았습니다: " + payment.status());
  }

  private void consumeOrderOutbox(ConsumeOrderOutboxMessageResult messageResult) {
    String type = messageResult.getType();

    if (isPaymentConfirmed(type)) {
      outboxProcessorService.markStatusIfAwaitingPayment(
          messageResult.getOrderId(), requireNonBlank("nextStatus", messageResult.getNextStatus()));
      return;
    }

    if (isPaymentPending(type)) {
      outboxProcessorService.createPaymentPendingOrder(messageResult);
      return;
    }

    if (isConfirmPaymentFailed(type) || isPrepareCompensate(type) || isInventoryRelease(type)) {
      long reservedQty = valueOrZero(messageResult.getReservedQty());
      inventoryOutboxOutboundPort.compensatePrepare(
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
              messageResult.getReasonCode(),
              messageResult.getAmount()));
      publishTargetRefunding(messageResult, idempotencyKey);
      releaseProductReservation(messageResult, idempotencyKey);
      return;
    }

    throw OrderCustomException.invalidArgument("Unsupported order outbox type: " + type);
  }

  private void releaseProductReservation(
      ConsumeOrderOutboxMessageResult messageResult, String idempotencyKey) {
    if (!TARGET_TYPE_PRODUCT.equals(requireNonBlank("targetType", messageResult.getTargetType()))) {
      return;
    }
    inventoryReservationEventOutboundPort.release(
        ReleaseInventoryReservationEventCommand.of(
            messageResult.getOrderId(),
            messageResult.getTargetId(),
            messageResult.getOrderedSub(),
            idempotencyKey,
            positiveOrThrow("reservedQty", messageResult.getReservedQty())));
  }

  private void publishTargetRefunding(
      ConsumeOrderOutboxMessageResult messageResult, String idempotencyKey) {
    String targetType = requireNonBlank("targetType", messageResult.getTargetType());
    if ("ORDER".equals(targetType)) return;
    if (TARGET_TYPE_PRODUCT.equals(targetType)) {
      inventoryOutboxOutboundPort.refund(
          RefundInventoryEventCommand.of(
              messageResult.getOrderId(),
              messageResult.getTargetId(),
              idempotencyKey,
              positiveOrThrow("reservedQty", messageResult.getReservedQty())));
      return;
    }

    if (TARGET_TYPE_EMOJI.equals(targetType)) {
      emojiItemEntitlementCommandOutboundPort.markRefundingItem(
          new MarkRefundingEmojiItemEntitlementCommand(
              messageResult.getOrderId(),
              messageResult.getOrderedSub(),
              targetType,
              idempotencyKey,
              messageResult.getReasonCode()));
      return;
    }

    if (TARGET_TYPE_MEME_EMOJI.equals(targetType)) {
      emojiItemEntitlementCommandOutboundPort.markRefundingItem(
          new MarkRefundingEmojiItemEntitlementCommand(
              messageResult.getOrderId(),
              messageResult.getOrderedSub(),
              targetType,
              idempotencyKey,
              messageResult.getReasonCode()));
      return;
    }

    if (TARGET_TYPE_PROMOTION.equals(targetType)
        || TARGET_TYPE_PROMOTION_REGISTRATION.equals(targetType)) {
      return;
    }

    throw OrderCustomException.invalidArgument("Unsupported refund targetType: " + targetType);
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
      throw OrderCustomException.invalidArgument(fieldName + " must be positive");
    }
    return value;
  }

  private long valueOrZero(Long value) {
    return value == null ? 0L : value;
  }

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw OrderCustomException.invalidArgument(fieldName + " must not be blank");
    }
    return value;
  }

  private String errorMessage(RuntimeException ex) {
    String message = ex.getMessage();
    return ex.getClass().getSimpleName()
        + (message == null || message.isBlank() ? "" : ": " + message);
  }
}
