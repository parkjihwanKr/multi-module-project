package com.memecommerce.inventory.infra.outbox.export.service;

import com.memecommerce.inventory.infra.outbox.export.adapter.InventoryOutboxOutboundAdapterV1;
import com.memecommerce.inventory.infra.outbox.export.constants.InventoryOutboxDdbConstants;
import com.memecommerce.inventory.infra.outbox.export.entity.InventoryOutbox;
import com.memecommerce.inventory.port.event.export.command.CompensatePrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.ConfirmPaymentInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.PrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.RefundInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryOutboxOutboundPortImplV1 implements InventoryOutboxOutboundPortV1 {
  private final Clock clock;
  private final InventoryOutboxOutboundAdapterV1 outboxRepository;

  @Override
  public void prepare(PrepareInventoryEventCommand command) {
    Instant now = Instant.now(clock);
    String type = InventoryOutboxDdbConstants.TYPE_PREPARE;
    outboxRepository.putIfAbsent(
        InventoryOutbox.of(
            outboxId(type, command.getOrderId(), command.getIdempotencyKey()),
            type,
            InventoryOutboxDdbConstants.STATUS_PENDING,
            command.getOrderId(),
            command.getProductId(),
            command.getOrderedSub(),
            command.getIdempotencyKey(),
            command.getReservedQty(),
            command.getInventoryAction(),
            command.getAppliedDelta(),
            false,
            false,
            payload(
                type,
                command.getOrderId(),
                command.getProductId(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                command.getReservedQty(),
                command.getInventoryAction(),
                command.getAppliedDelta(),
                false,
                false,
                now),
            now));
  }

  @Override
  public void confirmPayment(ConfirmPaymentInventoryEventCommand command) {
    Instant now = Instant.now(clock);
    String type = InventoryOutboxDdbConstants.TYPE_CONFIRM_PAYMENT;
    outboxRepository.putIfAbsent(
        InventoryOutbox.of(
            outboxId(type, command.getOrderId(), command.getIdempotencyKey()),
            type,
            InventoryOutboxDdbConstants.STATUS_PENDING,
            command.getOrderId(),
            command.getProductId(),
            command.getOrderedSub(),
            command.getIdempotencyKey(),
            command.getQuantity(),
            InventoryOutboxDdbConstants.ACTION_CONSUME_RESERVED_QTY,
            command.getQuantity(),
            false,
            false,
            payload(
                type,
                command.getOrderId(),
                command.getProductId(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                command.getQuantity(),
                InventoryOutboxDdbConstants.ACTION_CONSUME_RESERVED_QTY,
                command.getQuantity(),
                false,
                false,
                now),
            now));
  }

  @Override
  public void compensatePrepare(CompensatePrepareInventoryEventCommand command) {
    Instant now = Instant.now(clock);
    String type = InventoryOutboxDdbConstants.TYPE_COMPENSATE_PREPARE;
    outboxRepository.putIfAbsent(
        InventoryOutbox.of(
            outboxId(type, command.getOrderId(), command.getIdempotencyKey()),
            type,
            InventoryOutboxDdbConstants.STATUS_PENDING,
            command.getOrderId(),
            command.getProductId(),
            command.getOrderedSub(),
            command.getIdempotencyKey(),
            command.getReservedQty(),
            command.getInventoryAction(),
            command.getAppliedDelta(),
            command.isInventoryRollbackFailed(),
            command.isHoldRollbackFailed(),
            payload(
                type,
                command.getOrderId(),
                command.getProductId(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                command.getReservedQty(),
                command.getInventoryAction(),
                command.getAppliedDelta(),
                command.isInventoryRollbackFailed(),
                command.isHoldRollbackFailed(),
                now),
            now));
  }

  @Override
  public void refund(RefundInventoryEventCommand command) {
    Instant now = Instant.now(clock);
    String type = InventoryOutboxDdbConstants.TYPE_REFUND;
    outboxRepository.putIfAbsent(
        InventoryOutbox.of(
            outboxId(type, command.getOrderId(), command.getIdempotencyKey()),
            type,
            InventoryOutboxDdbConstants.STATUS_PENDING,
            command.getOrderId(),
            command.getProductId(),
            null,
            command.getIdempotencyKey(),
            command.getQuantity(),
            InventoryOutboxDdbConstants.ACTION_REFUND_RESTOCK,
            command.getQuantity(),
            false,
            false,
            payload(
                type,
                command.getOrderId(),
                command.getProductId(),
                null,
                command.getIdempotencyKey(),
                command.getQuantity(),
                InventoryOutboxDdbConstants.ACTION_REFUND_RESTOCK,
                command.getQuantity(),
                false,
                false,
                now),
            now));
  }

  private static String outboxId(String type, String orderId, String idempotencyKey) {
    return type
        + InventoryOutboxDdbConstants.ID_DELIMITER
        + orderId
        + InventoryOutboxDdbConstants.ID_DELIMITER
        + idempotencyKey;
  }

  private static String payload(
      String type,
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      String inventoryAction,
      long appliedDelta,
      boolean inventoryRollbackFailed,
      boolean holdRollbackFailed,
      Instant now) {
    return "{"
        + jsonField(InventoryOutboxDdbConstants.FIELD_TYPE, type)
        + ","
        + jsonField(InventoryOutboxDdbConstants.FIELD_ORDER_ID, orderId)
        + ","
        + jsonField(InventoryOutboxDdbConstants.FIELD_PRODUCT_ID, productId)
        + ","
        + jsonField(InventoryOutboxDdbConstants.FIELD_ORDERED_SUB, orderedSub)
        + ","
        + jsonField(InventoryOutboxDdbConstants.FIELD_IDEMPOTENCY_KEY, idempotencyKey)
        + ","
        + jsonNumberField(InventoryOutboxDdbConstants.FIELD_QTY, quantity)
        + ","
        + jsonField(InventoryOutboxDdbConstants.FIELD_INVENTORY_ACTION, inventoryAction)
        + ","
        + jsonNumberField(InventoryOutboxDdbConstants.FIELD_APPLIED_DELTA, appliedDelta)
        + ","
        + jsonBooleanField(
            InventoryOutboxDdbConstants.FIELD_INVENTORY_ROLLBACK_FAILED,
            inventoryRollbackFailed)
        + ","
        + jsonBooleanField(InventoryOutboxDdbConstants.FIELD_HOLD_ROLLBACK_FAILED, holdRollbackFailed)
        + ","
        + jsonNumberField(InventoryOutboxDdbConstants.FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static String jsonField(String name, String value) {
    return "\"" + escape(name) + "\":\"" + escape(value) + "\"";
  }

  private static String jsonNumberField(String name, long value) {
    return "\"" + escape(name) + "\":" + value;
  }

  private static String jsonBooleanField(String name, boolean value) {
    return "\"" + escape(name) + "\":" + value;
  }

  private static String escape(String value) {
    return value == null
        ? InventoryOutboxDdbConstants.EMPTY
        : value.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}
