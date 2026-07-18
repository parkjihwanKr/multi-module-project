package com.memecommerce.product.app.consumer.event;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxCommandOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.CreateCommerceCatalogOutboxCommand;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.product.contract.app.ProductConsumerEventApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductConsumerEventQueueMessage;
import com.memecommerce.product.contract.event.ProductEventTypes;
import com.memecommerce.product.port.consumer.event.service.ProductConsumerEventServiceV1;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductConsumerEventApplicationServiceImplV1
    implements ProductConsumerEventApplicationServiceV1 {

  private final ProductConsumerEventServiceV1 service;
  private final NotificationOutboundPortV1 notificationOutboundPort;
  private final Supplier<CommerceCatalogOutboxCommandOutboundPortV1> commerceCatalogOutboundPort;
  @Override
  public void consume(ProductConsumerEventQueueMessage message) {
    if (message == null || !ProductEventTypes.TYPE_PRODUCT_OUTBOX.equals(message.type())) {
      return;
    }

    if (!service.tryMarkProcessing(message.outboxId())) {
      return;
    }

    try {
      consumeProcessingMessage(message);
      service.markDone(message.outboxId());
    } catch (RuntimeException e) {
      service.markFailed(message.outboxId(), e.getMessage());
      throw e;
    }
  }


  private void consumeProcessingMessage(ProductConsumerEventQueueMessage message) {
    switch (message.eventType()) {
      case ProductEventTypes.PRODUCT_DRAFT_CREATED ->
          notificationOutboundPort.createOutbox(
              CreateNotificationOutboxCommand.productDraftCreated(
                  message.userSub(),
                  message.productId(),
                  message.productName(),
                  message.ownerNickname()));
      case ProductEventTypes.PRODUCT_APPROVED -> {
        notificationOutboundPort.createOutbox(
            productStatus(
                message,
                "Product approved",
                message.ownerNickname()
                    + "'s product '"
                    + message.productName()
                    + "' was approved."));
        commerceCatalogOutboundPort.get().createOutbox(
            CreateCommerceCatalogOutboxCommand.of(
                message.catalogOutboxId(),
                "PRODUCT",
                message.productId(),
                "APPROVED",
                message.catalogPayloadJson()));
      }

      case ProductEventTypes.PRODUCT_REJECTED ->
          notificationOutboundPort.createOutbox(
              productStatus(
                  message,
                  "Product rejected",
                  message.ownerNickname()
                      + "'s product '"
                      + message.productName()
                      + "' was rejected."));
      default -> throw new IllegalArgumentException(
          "Unsupported product event type: " + message.eventType());
    }
  }

  private static CreateNotificationOutboxCommand productStatus(
      ProductConsumerEventQueueMessage message,
      String title,
      String body) {
    return CreateNotificationOutboxCommand.productStatus(
        message.userSub(),
        "system",
        message.productId(),
        message.productName(),
        message.ownerNickname(),
        message.eventType(),
        "PRODUCT_STATUS",
        title,
        body);
  }
}
