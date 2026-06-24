package com.memecommerce.product.port.event.usecase.command;

import com.memecommerce.product.contract.event.PublishProductDraftCreatedToQueueRequest;
import com.memecommerce.product.port.event.usecase.message.ProductDraftCreatedSqsMessage;
import java.util.Collections;
import java.util.List;

public class PublishProductDraftCreatedToQueueCommand {
  private final List<ProductDraftCreatedSqsMessage> messages;

  private PublishProductDraftCreatedToQueueCommand(List<ProductDraftCreatedSqsMessage> messages) {
    this.messages = messages == null ? Collections.emptyList() : List.copyOf(messages);
  }

  public static PublishProductDraftCreatedToQueueCommand of(
      List<ProductDraftCreatedSqsMessage> messages) {
    return new PublishProductDraftCreatedToQueueCommand(messages);
  }

  public static PublishProductDraftCreatedToQueueCommand from(
      PublishProductDraftCreatedToQueueRequest request) {
    return new PublishProductDraftCreatedToQueueCommand(
        ProductDraftCreatedSqsMessage.fromList(request.getMessages()));
  }

  public static PublishProductDraftCreatedToQueueCommand empty() {
    return new PublishProductDraftCreatedToQueueCommand(Collections.emptyList());
  }

  public List<ProductDraftCreatedSqsMessage> getMessages() {
    return messages;
  }
}
