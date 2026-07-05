package com.memecommerce.notification.infra.service;

import com.memecommerce.notification.infra.repository.NotificationAtomicRepositoryImplV1;
import com.memecommerce.notification.port.service.NotificationCommandServiceV1;
import com.memecommerce.notification.port.usecase.command.DeleteNotificationCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationCommandServiceImplV1 implements NotificationCommandServiceV1 {

  private final NotificationAtomicRepositoryImplV1 notificationAtomicRepository;

  @Override
  public List<String> delete(DeleteNotificationCommand command) {
    return notificationAtomicRepository.deleteBulk(
        command.getIdList(), command.getSub());
  }
}
