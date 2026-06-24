package com.memecommerce.emoji.app.support;

import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.usecase.result.ApproveEmojiTxnResult;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import org.slf4j.Logger;

public final class ApproveEmojiPackNotificationSender {
  private ApproveEmojiPackNotificationSender() {}

  public static void sendQuietly(
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ApproveEmojiTxnResult result,
      Logger log) {
    if (result.getOwnerSub() == null || result.getOwnerSub().isBlank()) return;

    UserIdentitySnapshot userIdentitySnapshot = userQueryOutboundPort.getAdmin();

    try {
      notificationCommandOutboundPort.sendEmojiPack(
          SendEmojiPackCommand.of(
              result.getOwnerSub(),
              userIdentitySnapshot.getSub(),
              result.getId(),
              result.getName(),
              result.getStatus().getCode(),
              resolveApproveEmojiPackNotificationTitle(result),
              resolveApproveEmojiPackNotificationMessage(result),
              buildApproveEmojiPackPayloadJson(result)));
    } catch (Exception e) {
      log.warn(
          "Failed to send emoji pack review notification. emojiPackId={}",
          result.getId(),
          e);
    }
  }

  private static String resolveApproveEmojiPackNotificationTitle(ApproveEmojiTxnResult result) {
    return result.getStatus().equals(EmojiPackStatus.ACTIVE)
        ? "Emoji pack approved"
        : "Emoji pack rejected";
  }

  private static String resolveApproveEmojiPackNotificationMessage(ApproveEmojiTxnResult result) {
    String name = result.getName() == null
        ? "" : "\"" + result.getName() + "\" ";
    return result.getStatus().equals(EmojiPackStatus.ACTIVE)
        ? name + "emoji pack has been approved."
        : name + "emoji pack has been rejected.";
  }

  private static String buildApproveEmojiPackPayloadJson(ApproveEmojiTxnResult result) {
    return "{\"emojiPackId\":\"" + result.getId()
        + "\",\"status\":\"" + result.getStatus().getCode()
        + "\"}";
  }
}
