package com.memecommerce.product.port.stream.event.usecase.command;

import java.util.Collections;
import java.util.List;

public final class PublishProductStreamEventToQueueCommand {
  private final List<ProductStreamEventQueueMessage> messages;

  private PublishProductStreamEventToQueueCommand(List<ProductStreamEventQueueMessage> messages) {
    this.messages = messages == null ? Collections.emptyList() : List.copyOf(messages);
  }

  public static PublishProductStreamEventToQueueCommand of(
      List<ProductStreamEventQueueMessage> messages) {
    return new PublishProductStreamEventToQueueCommand(messages);
  }

  public static PublishProductStreamEventToQueueCommand empty() {
    return new PublishProductStreamEventToQueueCommand(Collections.emptyList());
  }

  public List<ProductStreamEventQueueMessage> getMessages() {
    return messages;
  }
}
