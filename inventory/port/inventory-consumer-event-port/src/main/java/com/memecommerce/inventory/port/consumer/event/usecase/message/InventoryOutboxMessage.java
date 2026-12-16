package com.memecommerce.inventory.port.consumer.event.usecase.message;

public record InventoryOutboxMessage(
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
