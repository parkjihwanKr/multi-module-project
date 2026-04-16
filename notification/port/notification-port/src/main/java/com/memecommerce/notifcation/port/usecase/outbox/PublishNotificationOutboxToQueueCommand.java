package com.memecommerce.notifcation.port.usecase.outbox;

import java.util.Collections;
import java.util.List;

public final class PublishNotificationOutboxToQueueCommand {

  private final List<String> notificationIds;

  private PublishNotificationOutboxToQueueCommand(List<String> notificationIds) {
    this.notificationIds = notificationIds == null ? List.of() : List.copyOf(notificationIds);
  }

  public static PublishNotificationOutboxToQueueCommand of(List<String> notificationIds) {
    return new PublishNotificationOutboxToQueueCommand(notificationIds);
  }

  public static PublishNotificationOutboxToQueueCommand empty() {
    return new PublishNotificationOutboxToQueueCommand(Collections.emptyList());
  }

  public List<String> getNotificationIds() {
    return notificationIds;
  }
}
