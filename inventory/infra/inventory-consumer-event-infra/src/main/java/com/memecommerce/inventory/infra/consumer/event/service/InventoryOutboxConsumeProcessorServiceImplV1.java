package com.memecommerce.inventory.infra.consumer.event.service;

import com.memecommerce.inventory.infra.consumer.event.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.infra.consumer.event.repository.InventoryOutboxConsumerRepositoryV1;
import com.memecommerce.inventory.infra.consumer.event.repository.InventoryReservationReleaseInboxRepositoryV1;
import com.memecommerce.inventory.port.consumer.event.service.InventoryOutboxConsumeProcessorServiceV1;
import com.memecommerce.inventory.port.consumer.event.usecase.command.ReserveInventoryCommand;
import com.memecommerce.inventory.port.consumer.event.usecase.command.RestockInventoryCommand;
import com.memecommerce.inventory.port.consumer.event.usecase.message.InventoryOutboxMessage;
import java.time.Clock;
import java.time.Instant;

/** 메시지 유형을 inventory 원자 갱신과 outbox 상태 전이로 조합한다. */
public class InventoryOutboxConsumeProcessorServiceImplV1
    implements InventoryOutboxConsumeProcessorServiceV1 {
  private static final String TYPE_CONFIRM_PAYMENT = "INVENTORY_CONFIRM_PAYMENT";
  private static final String TYPE_PREPARE = "INVENTORY_PREPARE";
  private static final String TYPE_COMPENSATE_PREPARE = "INVENTORY_COMPENSATE_PREPARE";
  private static final String TYPE_REFUND = "INVENTORY_REFUND";
  private static final String TYPE_RESERVATION_RELEASE = "INVENTORY_RESERVATION_RELEASE";
  private static final String ACTION_INCREASE_RESERVED = "INCREASE_RESERVED";
  private static final String ACTION_DECREASE_RESERVED = "DECREASE_RESERVED";

  private final Clock clock;
  private final InventoryOutboxConsumerRepositoryV1 outboxRepository;
  private final InventoryAtomicRepositoryV1 inventoryAtomicRepository;
  private final InventoryReservationReleaseInboxRepositoryV1 reservationReleaseInboxRepository;
  private java.util.function.Consumer<String> stockStatusSync = id -> {
    throw new IllegalStateException("상품 재고 상태 동기화가 구성되지 않았습니다.");
  };

  public InventoryOutboxConsumeProcessorServiceImplV1(Clock clock,
      InventoryOutboxConsumerRepositoryV1 outboxRepository, InventoryAtomicRepositoryV1 inventoryAtomicRepository,
      InventoryReservationReleaseInboxRepositoryV1 reservationReleaseInboxRepository,
      java.util.function.Consumer<String> stockStatusSync) {
    this(clock, outboxRepository, inventoryAtomicRepository, reservationReleaseInboxRepository);
    this.stockStatusSync = java.util.Objects.requireNonNull(stockStatusSync);
  }

  public InventoryOutboxConsumeProcessorServiceImplV1(
      Clock clock,
      InventoryOutboxConsumerRepositoryV1 outboxRepository,
      InventoryAtomicRepositoryV1 inventoryAtomicRepository,
      InventoryReservationReleaseInboxRepositoryV1 reservationReleaseInboxRepository) {
    if (clock == null || outboxRepository == null || inventoryAtomicRepository == null
        || reservationReleaseInboxRepository == null) {
      throw new IllegalArgumentException("consumer processor dependencies are required");
    }
    this.clock = clock;
    this.outboxRepository = outboxRepository;
    this.inventoryAtomicRepository = inventoryAtomicRepository;
    this.reservationReleaseInboxRepository = reservationReleaseInboxRepository;
  }

  @Override
  public void consume(InventoryOutboxMessage message) {
    requireNonBlank("id", message == null ? null : message.id());
    if (TYPE_RESERVATION_RELEASE.equals(message.type())) {
      consumeReservationRelease(message, now());
      return;
    }
    Instant now = now();
    if (!outboxRepository.tryMarkProcessing(message.id(), now, "INVENTORY_STOCK_CHANGED".equals(message.type()))) {
      return;
    }

    try {
      switch (message.type()) {
        case "INVENTORY_STOCK_CHANGED" -> stockStatusSync.accept(requireNonBlank("productId", message.productId()));
        case TYPE_PREPARE -> applyPrepareInventory(message, now);
        case TYPE_CONFIRM_PAYMENT ->
            inventoryAtomicRepository.consume(
                requireNonBlank("productId", message.productId()), positiveQty(message), now);
        case TYPE_COMPENSATE_PREPARE -> releaseIfPositive(message, now);
        case TYPE_REFUND ->
            inventoryAtomicRepository.refundRestock(
                RestockInventoryCommand.of(
                    requireNonBlank("productId", message.productId()),
                    positiveQty(message),
                    requireNonBlank("idempotencyKey", message.idempotencyKey())),
                now);
        default -> throw new IllegalArgumentException("Unsupported inventory outbox type: " + message.type());
      }
      outboxRepository.markDone(message.id(), now());
    } catch (Exception e) {
      outboxRepository.markFailed(message.id(), e.getMessage(), now());
      throw e;
    }
  }

  private void consumeReservationRelease(InventoryOutboxMessage message, Instant now) {
    boolean applied = reservationReleaseInboxRepository.releaseIfAbsent(
        message.id(),
        requireNonBlank("productId", message.productId()),
        positiveQty(message),
        now);
    if (!applied) {
      throw new IllegalStateException("재고 반환 이벤트를 처리할 수 없습니다.");
    }
  }

  private void releaseIfPositive(InventoryOutboxMessage message, Instant now) {
    Long qty = message.qty();
    if (qty == null || qty <= 0L) {
      return;
    }
    inventoryAtomicRepository.release(requireNonBlank("productId", message.productId()), qty, now);
  }

  private void applyPrepareInventory(InventoryOutboxMessage message, Instant now) {
    long qty = message.appliedDelta() == null ? positiveQty(message) : message.appliedDelta();
    String action = requireNonBlank("inventoryAction", message.inventoryAction());
    if (ACTION_INCREASE_RESERVED.equals(action)) {
      inventoryAtomicRepository.reserve(
          ReserveInventoryCommand.of(requireNonBlank("productId", message.productId()), qty), now);
      return;
    }
    if (ACTION_DECREASE_RESERVED.equals(action)) {
      inventoryAtomicRepository.release(requireNonBlank("productId", message.productId()), qty, now);
      return;
    }
    throw new IllegalArgumentException("Unsupported prepare inventory action: " + action);
  }

  private long positiveQty(InventoryOutboxMessage message) {
    Long qty = message.qty();
    if (qty == null || qty <= 0L) {
      throw new IllegalArgumentException("qty must be positive");
    }
    return qty;
  }

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
    return value;
  }

  private Instant now() {
    return Instant.now(clock);
  }
}
