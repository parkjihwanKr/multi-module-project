package com.memecommerce.product.app.event;

import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.product.contract.app.ProductEventApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductDraftCreatedQueueMessage;
import com.memecommerce.product.contract.event.PublishProductDraftCreatedToQueueRequest;
import com.memecommerce.product.port.event.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.event.usecase.command.PublishProductDraftCreatedToQueueCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductEventApplicationServiceImplV1 implements ProductEventApplicationServiceV1 {

  private final ProductDraftEventProcessorServiceV1 productDraftEventProcessorService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public void publishDraftCreated(PublishProductDraftCreatedToQueueRequest request) {
    PublishProductDraftCreatedToQueueCommand command =
        PublishProductDraftCreatedToQueueCommand.from(request);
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
