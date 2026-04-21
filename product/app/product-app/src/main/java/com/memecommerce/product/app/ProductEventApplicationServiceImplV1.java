package com.memecommerce.product.app;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.product.port.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.service.ProductEventApplicationServiceV1;
import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;
import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductEventApplicationServiceImplV1 implements ProductEventApplicationServiceV1 {

  private final ProductDraftEventProcessorServiceV1 productDraftEventProcessorService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public void publishDraftCreated(PublishProductDraftCreatedToQueueCommand command) {
    productDraftEventProcessorService.publishToQueue(command);
  }

  @Override
  public void consumeDraftCreated(ProductDraftCreatedQueueMessage message) {
    if (message == null
        || isBlank(message.productId())
        || isBlank(message.userSub())
        || isBlank(message.productName())
        || isBlank(message.ownerNickname())) {
      return;
    }

    notificationCommandOutboundPort.sendProductDraft(
        SendProductDraftCommand.of(
            message.userSub(), message.productId(), message.productName(), message.ownerNickname()));
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
