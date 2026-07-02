package com.memecommerce.reservation.infra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutboxRepositoryV1;
import com.memecommerce.reservation.port.event.service.InventoryReservationOutboxStreamProcessorServiceV1;
import com.memecommerce.reservation.port.event.usecase.message.InventoryReservationOutboxMessage;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

@RequiredArgsConstructor
public class InventoryReservationOutboxStreamProcessorServiceImplV1
    implements InventoryReservationOutboxStreamProcessorServiceV1 {
  private static final String STATUS_PENDING = "PENDING";

  private static final String TYPE_CONFIRM = "INVENTORY_RESERVATION_CONFIRM";
  private static final String TYPE_RELEASE = "INVENTORY_RESERVATION_RELEASE";
  private static final String TYPE_HOLD = "INVENTORY_RESERVATION_HOLD";

  private final Clock clock;
  private final InventoryReservationFactory inventoryReservationFactory;
  private final InventoryReservationQueryRepositoryV1 inventoryReservationQueryRepository;
  private final InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository;
  private final InventoryReservationOutboxRepositoryV1 outboxRepository;
  private final SqsClient sqs;
  private final String queueUrl;
  private final ObjectMapper objectMapper;

  @Override
  public void publishToQueue(List<InventoryReservationOutboxMessage> messages) {
    if (messages == null || messages.isEmpty()) return;

    for (InventoryReservationOutboxMessage message : messages) {
      if (!isPublishable(message)) {
        continue;
      }
      publish(message);
    }
  }

  @Override
  public void consume(InventoryReservationOutboxMessage message) {
    if (message == null || message.id() == null || message.id().isBlank())
      throw new IllegalArgumentException("inventory reservation outbox id is required");
    if (!outboxRepository.tryMarkProcessing(message.id(), now())) {
      return;
    }

    try {
      switch (message.type()) {
        case TYPE_HOLD -> holdReservation(message);
        case TYPE_CONFIRM -> consumeReservation(message);
        case TYPE_RELEASE -> releaseReservation(message);
        default ->
            throw new IllegalArgumentException(
                "Unsupported inventory reservation outbox type: " + message.type());
      }
      outboxRepository.markDone(message.id(), now());
    } catch (Exception e) {
      outboxRepository.markFailed(message.id(), e.getMessage(), now());
      throw e;
    }
  }

  private void consumeReservation(InventoryReservationOutboxMessage message) {
    InventoryReservation current = getReservation(message.orderId());
    if (current.getStatus() == InventoryReservationStatus.CONSUMED) {
      return;
    }
    InventoryReservation consumed = inventoryReservationFactory.consume(current, clock);
    inventoryReservationAtomicRepository.consume(consumed);
  }

  private void holdReservation(InventoryReservationOutboxMessage message) {
    InventoryReservation reservation =
        inventoryReservationFactory.hold(
            requireNonBlank("orderId", message.orderId()),
            requireNonBlank("productId", message.productId()),
            requirePositiveQty(message),
            java.time.Duration.ofMinutes(15),
            requireNonBlank("orderedSub", message.orderedSub()),
            requireNonBlank("idempotencyKey", message.idempotencyKey()),
            clock);
    inventoryReservationAtomicRepository.hold(reservation);
  }

  private void releaseReservation(InventoryReservationOutboxMessage message) {
    InventoryReservation current = getReservation(message.orderId());
    if (current.getStatus() == InventoryReservationStatus.RELEASED) {
      return;
    }
    InventoryReservation released =
        inventoryReservationFactory.release(
            current, requireNonBlank("idempotencyKey", message.idempotencyKey()), clock);
    inventoryReservationAtomicRepository.release(
        released, requireNonBlank("idempotencyKey", message.idempotencyKey()));
  }

  private InventoryReservation getReservation(String orderId) {
    return inventoryReservationQueryRepository
        .findById(requireNonBlank("orderId", orderId))
        .orElseThrow(
            () ->
                new InventoryReservationCustomException(
                    InventoryReservationExceptionCode.NOT_FOUND));
  }

  private boolean isPublishable(InventoryReservationOutboxMessage message) {
    return message != null
        && message.id() != null
        && !message.id().isBlank()
        && STATUS_PENDING.equals(message.status());
  }

  private void publish(InventoryReservationOutboxMessage message) {
    try {
      SendMessageRequest.Builder builder =
          SendMessageRequest.builder()
              .queueUrl(queueUrl)
              .messageBody(objectMapper.writeValueAsString(message));
      if (queueUrl.endsWith(".fifo")) {
        builder.messageGroupId("inventory-reservation-outbox").messageDeduplicationId(message.id());
      }
      sqs.sendMessage(builder.build());
    } catch (Exception e) {
      throw new RuntimeException("Inventory reservation outbox SQS publish failed", e);
    }
  }

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
    return value;
  }

  private Long requirePositiveQty(InventoryReservationOutboxMessage message) {
    if (message.qty() == null || message.qty() <= 0L) {
      throw new IllegalArgumentException("qty must be positive");
    }
    return message.qty();
  }

  private Instant now() {
    return Instant.now(clock);
  }
}
