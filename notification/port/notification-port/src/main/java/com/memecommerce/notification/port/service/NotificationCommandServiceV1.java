package com.memecommerce.notification.port.service;

import com.memecommerce.notification.port.usecase.command.DeleteNotificationCommand;
import java.util.List;

public interface NotificationCommandServiceV1 {
  List<String> delete(DeleteNotificationCommand command);
}
