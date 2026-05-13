package com.memecommerce.notification.infra.service;

import com.memecommerce.notifcation.port.repository.NotificationAtomicRepositoryV1;
import com.memecommerce.notifcation.port.service.NotificationCommandServiceV1;
import com.memecommerce.notifcation.port.usecase.command.DeleteNotificationCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationCommandServiceImplV1 implements NotificationCommandServiceV1 {

  private final NotificationAtomicRepositoryV1 notificationAtomicRepository;

  @Override
  public List<String> delete(DeleteNotificationCommand command) {
    return notificationAtomicRepository.deleteBulk(
        command.getIdList(), command.getSub());
  }
}
