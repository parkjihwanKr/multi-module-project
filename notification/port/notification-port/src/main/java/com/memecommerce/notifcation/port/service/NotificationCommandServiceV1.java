package com.memecommerce.notifcation.port.service;

import com.memecommerce.notifcation.port.usecase.command.DeleteNotificationCommand;
import java.util.List;

public interface NotificationCommandServiceV1 {
  List<String> delete(DeleteNotificationCommand command);
}
