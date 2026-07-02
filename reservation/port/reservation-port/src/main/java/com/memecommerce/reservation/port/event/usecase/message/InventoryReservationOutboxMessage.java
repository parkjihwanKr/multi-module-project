package com.memecommerce.reservation.port.event.usecase.message;

public record InventoryReservationOutboxMessage(
    String id,
    String type,
    String status,
    String orderId,
    String productId,
    String orderedSub,
    String idempotencyKey,
    Long qty,
    String inventoryAction,
    Long appliedDelta,
    Boolean inventoryRollbackFailed,
    Boolean holdRollbackFailed,
    String payload,
    Long createdAt) {}
