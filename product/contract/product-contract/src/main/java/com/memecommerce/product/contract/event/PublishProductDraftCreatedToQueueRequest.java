package com.memecommerce.product.contract.event;

import java.util.Collections;
import java.util.List;

public final class PublishProductDraftCreatedToQueueRequest {
  private final List<ProductDraftCreatedQueueMessage> messages;

  private PublishProductDraftCreatedToQueueRequest(List<ProductDraftCreatedQueueMessage> messages) {
    this.messages = messages == null ? Collections.emptyList() : List.copyOf(messages);
  }

  public static PublishProductDraftCreatedToQueueRequest of(
      List<ProductDraftCreatedQueueMessage> messages) {
    return new PublishProductDraftCreatedToQueueRequest(messages);
  }

  public static PublishProductDraftCreatedToQueueRequest empty() {
    return new PublishProductDraftCreatedToQueueRequest(Collections.emptyList());
  }

  public List<ProductDraftCreatedQueueMessage> getMessages() {
    return messages;
  }
}
