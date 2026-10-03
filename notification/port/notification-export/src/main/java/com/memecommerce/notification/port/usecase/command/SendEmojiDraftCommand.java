package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import java.time.Instant;

public final class SendEmojiDraftCommand {
   private final String recipientSub;
   private final String emojiPackId;
   private final String emojiPackName;

   private SendEmojiDraftCommand(String recipientSub, String emojiPackId, String emojiPackName) {
      this.recipientSub = recipientSub;
      this.emojiPackId = emojiPackId;
      this.emojiPackName = emojiPackName;
   }

   public static SendEmojiDraftCommand of(String recipientSub, String emojiPackId, String emojiPackName) {
      return new SendEmojiDraftCommand(recipientSub, emojiPackId, emojiPackName);
   }

   public static Notification toNotification(Instant now, SendEmojiDraftCommand command) {
      return NotificationFactory.of(now, "emoji", "EmojiPack", command.emojiPackId, NotificationConstants.EVENT_TYPE_EMOJI_DRAFT_CREATED, "EMOJI_DRAFT", NotificationAudienceType.USER, NotificationAudienceType.SYSTEM, NotificationChannel.IN_APP, NotificationSeverity.NORMAL, command.recipientSub, "system", command.recipientSub, NotificationConstants.EVENT_TYPE_EMOJI_DRAFT_CREATED, "이모지 초안이 등록되었습니다.", "'" + command.emojiPackName + "' 이모지 초안이 등록되었습니다.", "emoji-draft-created:" + command.emojiPackId, "{\"emojiPackId\":\"" + command.emojiPackId + "\",\"emojiPackName\":\"" + command.emojiPackName + "\"}", "{\"emojiPackId\":\"" + command.emojiPackId + "\",\"eventType\":\"" + NotificationConstants.EVENT_TYPE_EMOJI_DRAFT_CREATED + "\"}");
   }
}
