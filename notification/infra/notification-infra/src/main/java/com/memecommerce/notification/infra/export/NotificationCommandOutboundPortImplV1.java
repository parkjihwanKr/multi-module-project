package com.memecommerce.notification.infra.export;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.infra.repository.NotificationAtomicRepositoryImplV1;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notification.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.notification.port.usecase.command.SendEmojiDraftCommand;
import com.memecommerce.notification.port.usecase.command.SendMemeEmojiFinalSubmissionCommand;
import com.memecommerce.notification.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notification.port.usecase.command.SendOrderCommand;
import com.memecommerce.notification.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.notification.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.notification.port.usecase.command.SendPromotionCommand;
import com.memecommerce.notification.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.notification.port.usecase.command.SendRoleProofFilesCommand;
import com.memecommerce.notification.port.usecase.command.SendNotificationCommand;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationCommandOutboundPortImplV1 implements NotificationCommandOutboundPortV1 {

  private final Clock clock;
  private final NotificationAtomicRepositoryImplV1 adapter;

  @Override
  public NotificationSnapshot send(SendNotificationCommand command) {
    Notification notification = SendNotificationCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendMemeEmojiCommission(SendMemeEmojiCommissionCommand command) {
    Notification notification = SendMemeEmojiCommissionCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendEmojiPack(SendEmojiPackCommand command) {
    Notification notification = SendEmojiPackCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendEmojiDraft(SendEmojiDraftCommand command) {
    Notification notification = SendEmojiDraftCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendRoleProofFiles(SendRoleProofFilesCommand command) {
    Notification notification = SendRoleProofFilesCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendMemeEmojiFinalSubmission(
      SendMemeEmojiFinalSubmissionCommand command) {
    Notification notification = SendMemeEmojiFinalSubmissionCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendBroadcast(SendBroadcastCommand command) {
    Notification notification = SendBroadcastCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendProductDraft(SendProductDraftCommand command) {
    Notification notification = SendProductDraftCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendProductStatus(SendProductStatusCommand command) {
    Notification notification = SendProductStatusCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendPromotionDraft(SendPromotionDraftCommand command) {
    Notification notification = SendPromotionDraftCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendPromotionPaymentFailure(SendPromotionCommand command){
    Notification notification = SendPromotionCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendOrderPaymentFailure(SendOrderCommand command) {
    Notification notification = SendOrderCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  @Override
  public NotificationSnapshot sendPromotionStart(SendPromotionCommand command){
    return sendPromotion(command);
  }

  @Override
  public NotificationSnapshot sendPromotionEnd(SendPromotionCommand command) {
    return sendPromotion(command);
  }

  private NotificationSnapshot sendPromotion(SendPromotionCommand command) {
    Notification notification = SendPromotionCommand.toNotification(getNow(), command);
    adapter.create(notification);
    return NotificationSnapshot.from(notification);
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
