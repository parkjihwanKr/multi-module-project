package com.memecommerce.memeemoji.app.notification;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.MemeEmojiNotificationSender;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.notifcation.domain.entity.NotificationAudienceType;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
class MemeEmojiCreateDraftNotificationSender {

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final MemeEmojiNotificationSender sender;

  void send(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    try {
      sendEmojiOwnerCommissionRequest(requester, memeSnapshot, emojiPackSnapshot, memeEmojiPack);
    } catch (Exception e) {
      log.warn("Failed to send emoji owner commission notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }

    try {
      sendAdminCommissionReview(requester, memeSnapshot, emojiPackSnapshot, memeEmojiPack);
    } catch (Exception e) {
      log.warn("Failed to send admin meme-emoji commission notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }
  }

  private void sendEmojiOwnerCommissionRequest(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    sender.send(
        emojiPackSnapshot.getOwnerSub(),
        requester,
        memeSnapshot,
        emojiPackSnapshot,
        memeEmojiPack.getId(),
        memeEmojiPack.getName(),
        NotificationAudienceType.OWNER,
        "Meme emoji commission request",
        "A meme emoji draft was created for review.",
        "MEME_EMOJI_OWNER_COMMISSION_REQUEST",
        "meme-emoji:owner:" + memeEmojiPack.getId() + ":" + emojiPackSnapshot.getOwnerSub());
  }

  private void sendAdminCommissionReview(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    UserIdentitySnapshot admin = userQueryOutboundPort.getAdmin();
    if (admin == null || admin.getSub() == null || admin.getSub().isBlank()) {
      return;
    }
    if (admin.getSub().equals(emojiPackSnapshot.getOwnerSub())) {
      return;
    }

    sender.send(
        admin.getSub(),
        requester,
        memeSnapshot,
        emojiPackSnapshot,
        memeEmojiPack.getId(),
        memeEmojiPack.getName(),
        NotificationAudienceType.ADMIN,
        "Meme emoji draft review",
        "A meme emoji draft is waiting for admin review.",
        "MEME_EMOJI_ADMIN_COMMISSION_REVIEW",
        "meme-emoji:admin:" + memeEmojiPack.getId() + ":" + admin.getSub());
  }
}
