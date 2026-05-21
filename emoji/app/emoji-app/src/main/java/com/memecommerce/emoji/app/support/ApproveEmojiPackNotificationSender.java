package com.memecommerce.emoji.app.support;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import org.slf4j.Logger;

public final class ApproveEmojiPackNotificationSender {
  private ApproveEmojiPackNotificationSender() {}

  public static void sendQuietly(
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      EmojiPack emojiPack,
      Logger log) {
    if (emojiPack.getOwnerSub() == null || emojiPack.getOwnerSub().isBlank()) return;

    UserIdentitySnapshot userIdentitySnapshot = userQueryOutboundPort.getAdmin();

    try {
      notificationCommandOutboundPort.sendEmojiPack(
          SendEmojiPackCommand.of(
              emojiPack.getOwnerSub(),
              userIdentitySnapshot.getSub(),
              emojiPack.getId(),
              emojiPack.getName(),
              emojiPack.getStatus().getCode(),
              resolveApproveEmojiPackNotificationTitle(emojiPack),
              resolveApproveEmojiPackNotificationMessage(emojiPack),
              buildApproveEmojiPackPayloadJson(emojiPack)));
    } catch (Exception e) {
      log.warn(
          "Failed to send emoji pack review notification. emojiPackId={}",
          emojiPack.getId(),
          e);
    }
  }

  private static String resolveApproveEmojiPackNotificationTitle(EmojiPack emojiPack) {
    return emojiPack.getStatus().equals(EmojiPackStatus.ACTIVE)
        ? "Emoji pack approved"
        : "Emoji pack rejected";
  }

  private static String resolveApproveEmojiPackNotificationMessage(EmojiPack emojiPack) {
    String name = emojiPack.getName() == null
        ? "" : "\"" + emojiPack.getName() + "\" ";
    return emojiPack.getStatus().equals(EmojiPackStatus.ACTIVE)
        ? name + "emoji pack has been approved."
        : name + "emoji pack has been rejected.";
  }

  private static String buildApproveEmojiPackPayloadJson(EmojiPack emojiPack) {
    return "{\"emojiPackId\":\"" + emojiPack.getId()
        + "\",\"status\":\"" + emojiPack.getStatus().getCode()
        + "\"}";
  }
}
