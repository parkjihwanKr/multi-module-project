package com.memecommerce.reservation.infra.event.export.service;

import com.memecommerce.reservation.infra.event.export.record.InventoryReservationEventOutboxItem;
import com.memecommerce.reservation.infra.event.export.repository.InventoryReservationEventOutboxDdbAdapterV1;
import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.HoldInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import java.time.Clock;
import java.time.Instant;

public class InventoryReservationEventOutboundPortImplV1
    implements InventoryReservationEventOutboundPortV1 {
  private static final String FIELD_TYPE = "type";
  private static final String FIELD_ORDER_ID = "orderId";
  private static final String FIELD_PRODUCT_ID = "productId";
  private static final String FIELD_ORDERED_SUB = "orderedSub";
  private static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  private static final String FIELD_QTY = "qty";
  private static final String FIELD_CREATED_AT = "createdAt";
  private static final String TYPE_HOLD = "INVENTORY_RESERVATION_HOLD";
  private static final String TYPE_CONFIRM = "INVENTORY_RESERVATION_CONFIRM";
  private static final String TYPE_RELEASE = "INVENTORY_RESERVATION_RELEASE";
  private static final String EMPTY = "";
  private static final String ID_DELIMITER = "#";

  private final Clock clock;
  private final InventoryReservationEventOutboxDdbAdapterV1 outboxAdapter;

  public InventoryReservationEventOutboundPortImplV1(
      Clock clock, InventoryReservationEventOutboxDdbAdapterV1 outboxAdapter) {
    if (clock == null) {
      throw new IllegalArgumentException("clock is required");
    }
    if (outboxAdapter == null) {
      throw new IllegalArgumentException("outboxAdapter is required");
    }
    this.clock = clock;
    this.outboxAdapter = outboxAdapter;
  }

  @Override
  public void hold(HoldInventoryReservationEventCommand command) {
    Instant now = Instant.now(clock);
    putIfAbsent(
        TYPE_HOLD,
        command.getOrderId(),
        command.getProductId(),
        command.getOrderedSub(),
        command.getIdempotencyKey(),
        command.getQuantity(),
        now);
  }

  @Override
  public void confirm(ConfirmInventoryReservationEventCommand command) {
    Instant now = Instant.now(clock);
    putIfAbsent(
        TYPE_CONFIRM,
        command.getOrderId(),
        null,
        null,
        command.getIdempotencyKey(),
        command.getQuantity(),
        now);
  }

  @Override
  public void release(ReleaseInventoryReservationEventCommand command) {
    Instant now = Instant.now(clock);
    putIfAbsent(
        TYPE_RELEASE,
        command.getOrderId(),
        command.getProductId(),
        command.getOrderedSub(),
        command.getIdempotencyKey(),
        command.getQuantity(),
        now);
  }

  private void putIfAbsent(
      String type,
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long quantity,
      Instant now) {
    String outboxId = type + ID_DELIMITER + orderId + ID_DELIMITER + idempotencyKey;
    outboxAdapter.putIfAbsent(
        new InventoryReservationEventOutboxItem(
            outboxId,
            type,
            orderId,
            productId,
            orderedSub,
            idempotencyKey,
            quantity,
            payload(type, orderId, productId, orderedSub, idempotencyKey, quantity, now),
            now));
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
        + jsonField(FIELD_TYPE, type)
        + ","
        + jsonField(FIELD_ORDER_ID, orderId)
        + ","
        + jsonField(FIELD_PRODUCT_ID, productId)
        + ","
        + jsonField(FIELD_ORDERED_SUB, orderedSub)
        + ","
        + jsonField(FIELD_IDEMPOTENCY_KEY, idempotencyKey)
        + ","
        + jsonNumberField(FIELD_QTY, quantity)
        + ","
        + jsonNumberField(FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static String jsonField(String name, String value) {
    return "\"" + escape(name) + "\":\"" + escape(value) + "\"";
  }

  private static String jsonNumberField(String name, long value) {
    return "\"" + escape(name) + "\":" + value;
  }

  private static String escape(String value) {
    return value == null ? EMPTY : value.replace("\\", "\\\\").replace("\"", "\\\"");
  }

}
