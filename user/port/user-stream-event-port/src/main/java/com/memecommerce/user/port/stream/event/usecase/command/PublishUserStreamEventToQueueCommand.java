package com.memecommerce.user.port.stream.event.usecase.command;

import com.memecommerce.user.port.stream.event.usecase.message.UserStreamEventQueueMessage;
import java.util.Collections;
import java.util.List;

public class PublishUserStreamEventToQueueCommand {
  private final List<UserStreamEventQueueMessage> messages;

  private PublishUserStreamEventToQueueCommand(List<UserStreamEventQueueMessage> messages) {
    this.messages = messages == null ? Collections.emptyList() : List.copyOf(messages);
  }

  public static PublishUserStreamEventToQueueCommand of(
      List<UserStreamEventQueueMessage> messages) {
    return new PublishUserStreamEventToQueueCommand(messages);
  }

  public static PublishUserStreamEventToQueueCommand empty() {
    return new PublishUserStreamEventToQueueCommand(Collections.emptyList());
  }

  public List<UserStreamEventQueueMessage> getMessages() {
    return messages;
  }
}
