package com.memecommerce.notifcation.infra.export;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.repository.NotificationAtomicRepositoryV1;
import com.memecommerce.notifcation.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notifcation.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notifcation.port.usecase.snapshot.NotificationSnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationCommandOutboundPortImplV1 implements NotificationCommandOutboundPortV1 {

  private final Clock clock;
  private final NotificationAtomicRepositoryV1 notificationAtomicRepository;

  @Override
  public NotificationSnapshot sendMemeEmojiCommission(SendMemeEmojiCommissionCommand command) {
    Instant now = Instant.now(clock);

    Notification notification = SendMemeEmojiCommissionCommand.toNotification(now, command);

    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendBroadcast(SendBroadcastCommand command) {
    Instant now = Instant.now(clock);

    Notification notification = SendBroadcastCommand.toNotification(now, command);

    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }
}
