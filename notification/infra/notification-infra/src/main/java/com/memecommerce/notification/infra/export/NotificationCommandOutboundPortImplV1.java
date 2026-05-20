package com.memecommerce.notification.infra.export;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.repository.NotificationAtomicRepositoryV1;
import com.memecommerce.notifcation.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notifcation.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.notifcation.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notifcation.port.usecase.command.SendOrderCommand;
import com.memecommerce.notifcation.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.notifcation.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionCommand;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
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
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) 알림 도메인화
    Notification notification = SendMemeEmojiCommissionCommand.toNotification(now, command);

    // 3) 알림 생성 및 스냅샷 응답
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendEmojiPack(SendEmojiPackCommand command) {
    Instant now = Instant.now(clock);
    Notification notification = SendEmojiPackCommand.toNotification(now, command);
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendBroadcast(SendBroadcastCommand command) {
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) 알림 도메인화
    Notification notification = SendBroadcastCommand.toNotification(now, command);

    // 3) 알림 생성 및 스냅샷 응답
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendProductDraft(SendProductDraftCommand command) {
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) 알림 도메인화
    Notification notification = SendProductDraftCommand.toNotification(now, command);

    // 3) 알림 생성 및 스냅샷 응답
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendProductStatus(SendProductStatusCommand command) {
    Instant now = Instant.now(clock);
    Notification notification = SendProductStatusCommand.toNotification(now, command);
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendPromotionDraft(SendPromotionDraftCommand command) {
    Instant now = Instant.now(clock);
    Notification notification = SendPromotionDraftCommand.toNotification(now, command);
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendPromotionPaymentFailure(SendPromotionCommand command){
    Instant now = Instant.now(clock);
    Notification notification = SendPromotionCommand.toNotification(now, command);
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendOrderPaymentFailure(SendOrderCommand command) {
    Instant now = Instant.now(clock);
    Notification notification = SendOrderCommand.toNotification(now, command);
    notificationAtomicRepository.create(notification);
    return NotificationSnapshot.from(notification);
  }
}
