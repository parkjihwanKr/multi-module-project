package com.memecommerce.reservation.infra.export;

import com.memecommerce.reservation.infra.outbox.InventoryReservationOutbox;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutboxDdbConstants;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutboxRepositoryV1;
import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.HoldInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import java.time.Clock;
import java.time.Instant;

public class InventoryReservationEventOutboundPortImplV1
    implements InventoryReservationEventOutboundPortV1 {
  private final Clock clock;
  private final InventoryReservationOutboxRepositoryV1 outboxRepository;

  public InventoryReservationEventOutboundPortImplV1(
      Clock clock, InventoryReservationOutboxRepositoryV1 outboxRepository) {
    this.clock = clock;
    this.outboxRepository = outboxRepository;
  }

  @Override
  public void hold(HoldInventoryReservationEventCommand command) {
    Instant now = Instant.now(clock);
    String type = InventoryReservationOutboxDdbConstants.TYPE_HOLD;
    outboxRepository.putIfAbsent(
        InventoryReservationOutbox.of(
            outboxId(type, command.getOrderId(), command.getIdempotencyKey()),
            type,
            InventoryReservationOutboxDdbConstants.STATUS_PENDING,
            command.getOrderId(),
            command.getProductId(),
            command.getOrderedSub(),
            command.getIdempotencyKey(),
            command.getQuantity(),
            payload(
                type,
                command.getOrderId(),
                command.getProductId(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                command.getQuantity(),
                now),
            now));
  }

  @Override
  public void confirm(ConfirmInventoryReservationEventCommand command) {
    Instant now = Instant.now(clock);
    String type = InventoryReservationOutboxDdbConstants.TYPE_CONFIRM;
    outboxRepository.putIfAbsent(
        InventoryReservationOutbox.of(
            outboxId(type, command.getOrderId(), command.getIdempotencyKey()),
            type,
            InventoryReservationOutboxDdbConstants.STATUS_PENDING,
            command.getOrderId(),
            null,
            null,
            command.getIdempotencyKey(),
            command.getQuantity(),
            payload(
                type,
                command.getOrderId(),
                null,
                null,
                command.getIdempotencyKey(),
                command.getQuantity(),
                now),
            now));
  }

  @Override
  public void release(ReleaseInventoryReservationEventCommand command) {
    Instant now = Instant.now(clock);
    String type = InventoryReservationOutboxDdbConstants.TYPE_RELEASE;
    outboxRepository.putIfAbsent(
        InventoryReservationOutbox.of(
            outboxId(type, command.getOrderId(), command.getIdempotencyKey()),
            type,
            InventoryReservationOutboxDdbConstants.STATUS_PENDING,
            command.getOrderId(),
            command.getProductId(),
            command.getOrderedSub(),
            command.getIdempotencyKey(),
            command.getQuantity(),
            payload(
                type,
                command.getOrderId(),
                command.getProductId(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                command.getQuantity(),
                now),
            now));
  }

  private static String outboxId(String type, String orderId, String idempotencyKey) {
    return type
        + InventoryReservationOutboxDdbConstants.ID_DELIMITER
        + orderId
        + InventoryReservationOutboxDdbConstants.ID_DELIMITER
        + idempotencyKey;
  }

  private static String payload(
      String type,
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      Instant now) {
    return "{"
        + jsonField(InventoryReservationOutboxDdbConstants.FIELD_TYPE, type)
        + ","
        + jsonField(InventoryReservationOutboxDdbConstants.FIELD_ORDER_ID, orderId)
        + ","
        + jsonField(InventoryReservationOutboxDdbConstants.FIELD_PRODUCT_ID, productId)
        + ","
        + jsonField(InventoryReservationOutboxDdbConstants.FIELD_ORDERED_SUB, orderedSub)
        + ","
        + jsonField(InventoryReservationOutboxDdbConstants.FIELD_IDEMPOTENCY_KEY, idempotencyKey)
        + ","
        + jsonNumberField(InventoryReservationOutboxDdbConstants.FIELD_QTY, quantity)
        + ","
        + jsonNumberField(
            InventoryReservationOutboxDdbConstants.FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static String jsonField(String name, String value) {
    return "\"" + escape(name) + "\":\"" + escape(value) + "\"";
  }

  private static String jsonNumberField(String name, long value) {
    return "\"" + escape(name) + "\":" + value;
  }

  private static String escape(String value) {
    return value == null
        ? InventoryReservationOutboxDdbConstants.EMPTY
        : value.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}
