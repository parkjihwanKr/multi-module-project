package com.memecommerce.notification.port.service;

import com.memecommerce.notification.port.usecase.command.DeleteNotificationCommand;
import com.memecommerce.notification.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;
import java.util.List;

public interface NotificationCommandServiceV1 {
  List<String> delete(DeleteNotificationCommand command);
  NotificationSnapshot sendBroadcast(SendBroadcastCommand command);
  void markReadList(List<String> idList);
}
