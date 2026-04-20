package com.memecommerce.product.port.usecase.event;

import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;
import java.util.Collections;
import java.util.List;

public final class PublishProductDraftCreatedToQueueCommand {
  private final List<ProductDraftCreatedQueueMessage> messages;

  private PublishProductDraftCreatedToQueueCommand(List<ProductDraftCreatedQueueMessage> messages) {
    this.messages = messages == null ? Collections.emptyList() : List.copyOf(messages);
  }

  public static PublishProductDraftCreatedToQueueCommand of(
      List<ProductDraftCreatedQueueMessage> messages) {
    return new PublishProductDraftCreatedToQueueCommand(messages);
  }

  public static PublishProductDraftCreatedToQueueCommand empty() {
    return new PublishProductDraftCreatedToQueueCommand(Collections.emptyList());
  }

  public List<ProductDraftCreatedQueueMessage> getMessages() {
    return messages;
  }
}
