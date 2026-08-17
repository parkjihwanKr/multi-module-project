package com.memecommerce.notification.infra.service;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.infra.repository.NotificationAtomicRepositoryImplV1;
import com.memecommerce.notification.port.service.NotificationCommandServiceV1;
import com.memecommerce.notification.port.usecase.command.DeleteNotificationCommand;
import com.memecommerce.notification.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationCommandServiceImplV1 implements NotificationCommandServiceV1 {

  private final Clock clock;
  private final NotificationAtomicRepositoryImplV1 notificationAtomicRepository;

  @Override
  public List<String> delete(DeleteNotificationCommand command) {
    return notificationAtomicRepository.deleteBulk(
        command.getIdList(), command.getSub());
  }

  @Override
  public NotificationSnapshot sendBroadcast(SendBroadcastCommand command) {
    Notification notification = SendBroadcastCommand.toNotification(Instant.now(clock), command);
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public void markReadList(List<String> idList) {
    notificationAtomicRepository.markReadList(idList);
  }
}
