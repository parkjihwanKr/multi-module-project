package com.memecommerce.notification.port.stream.event.usecase.command;

import com.memecommerce.notification.port.stream.event.usecase.type.NotificationOutboxActionType;
import java.util.Collections;
import java.util.List;

public final class PublishNotificationOutboxToQueueCommand {

  private final List<String> notificationIds;
  private final NotificationOutboxActionType actionType;

  private PublishNotificationOutboxToQueueCommand(
      List<String> notificationIds,
      NotificationOutboxActionType actionType
  ) {
    this.notificationIds = notificationIds == null ? List.of() : List.copyOf(notificationIds);
    this.actionType =
        actionType == null ? NotificationOutboxActionType.NOTIFICATION_PROCESS_DELIVERY : actionType;
  }

  public static PublishNotificationOutboxToQueueCommand of(List<String> notificationIds) {
    return new PublishNotificationOutboxToQueueCommand(
        notificationIds, NotificationOutboxActionType.NOTIFICATION_PROCESS_DELIVERY);
  }

  public static PublishNotificationOutboxToQueueCommand markRead(List<String> notificationIds) {
    return new PublishNotificationOutboxToQueueCommand(
        notificationIds, NotificationOutboxActionType.NOTIFICATION_MARK_READ);
  }

  public static PublishNotificationOutboxToQueueCommand softDelete(List<String> notificationIds) {
    return new PublishNotificationOutboxToQueueCommand(
        notificationIds, NotificationOutboxActionType.NOTIFICATION_SOFT_DELETE);
  }

  public static PublishNotificationOutboxToQueueCommand empty() {
    return new PublishNotificationOutboxToQueueCommand(
        Collections.emptyList(), NotificationOutboxActionType.NOTIFICATION_PROCESS_DELIVERY);
  }

  public List<String> getNotificationIds() {
    return notificationIds;
  }

  public NotificationOutboxActionType getActionType() {
    return actionType;
  }
}
