package com.memecommerce.memeemoji.app.notification;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class MemeEmojiNotificationSender {

  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  public void send(
      String recipientSub,
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      String memeEmojiId,
      String memeEmojiName,
      NotificationAudienceType audienceType,
      String title,
      String message,
      String templateCode,
      String dedupeKey) {
    if (recipientSub == null || recipientSub.isBlank()) {
      return;
    }

    NotificationSnapshot notificationSnapshot =
        notificationCommandOutboundPort.sendMemeEmojiCommission(
            SendMemeEmojiCommissionCommand.builder()
                .recipientSub(recipientSub)
                .senderSub(requester.getSub())
                .memeEmojiId(memeEmojiId)
                .memeId(memeSnapshot.getId())
                .memeName(memeSnapshot.getName())
                .emojiId(emojiPackSnapshot.getId())
                .emojiName(emojiPackSnapshot.getName())
                .memeEmojiName(memeEmojiName)
                .audienceType(audienceType)
                .senderAudienceType(resolveSenderAudienceType(requester))
                .channel(NotificationChannel.IN_APP)
                .severity(NotificationSeverity.NORMAL)
                .title(title)
                .message(message)
                .templateCode(templateCode)
                .dedupeKey(dedupeKey)
                .payloadJson(buildPayloadJson(memeEmojiId, memeSnapshot.getId(), emojiPackSnapshot.getId()))
                .build());

    if (notificationSnapshot != null) {
      log.info("Sent meme-emoji notification. notificationId={}, memeEmojiId={}, recipientSub={}, templateCode={}",
          notificationSnapshot.getId(), memeEmojiId, recipientSub, templateCode);
    }
  }

  private NotificationAudienceType resolveSenderAudienceType(UserIdentitySnapshot requester) {
    if (requester == null || requester.getRole() == null) {
      return NotificationAudienceType.USER;
    }
    return MemeEmojiRoleAuthorities.ADMIN.equals(requester.getRole())
        ? NotificationAudienceType.ADMIN
        : NotificationAudienceType.USER;
  }

  private String buildPayloadJson(String id, String memeId, String emojiId) {
    return "{\"memeEmojiId\":\"" + id
        + "\",\"memeId\":\"" + memeId
        + "\",\"emojiId\":\"" + emojiId
        + "\"}";
  }
}
