package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import java.time.Instant;

public final class SendMemeEmojiFinalSubmissionCommand {
   private final String recipientSub;
   private final String memeEmojiId;

   private SendMemeEmojiFinalSubmissionCommand(String recipientSub, String memeEmojiId) {
      this.recipientSub = recipientSub;
      this.memeEmojiId = memeEmojiId;
   }

   public static SendMemeEmojiFinalSubmissionCommand of(String recipientSub, String memeEmojiId) {
      return new SendMemeEmojiFinalSubmissionCommand(recipientSub, memeEmojiId);
   }

   public static Notification toNotification(Instant now, SendMemeEmojiFinalSubmissionCommand command) {
      return NotificationFactory.of(now, "meme-emoji", "MemeEmoji", command.memeEmojiId, NotificationConstants.EVENT_TYPE_MEME_EMOJI_FINALS_SUBMITTED, "MEME_EMOJI_FINALS", NotificationAudienceType.USER, NotificationAudienceType.SYSTEM, NotificationChannel.IN_APP, NotificationSeverity.NORMAL, command.recipientSub, "system", command.recipientSub, NotificationConstants.EVENT_TYPE_MEME_EMOJI_FINALS_SUBMITTED, "밈모지 최종안이 제출되었습니다.", "밈모지 최종안이 성공적으로 제출되었습니다.", "meme-emoji-finals-submitted:" + command.memeEmojiId, "{\"memeEmojiId\":\"" + command.memeEmojiId + "\"}", "{\"memeEmojiId\":\"" + command.memeEmojiId + "\",\"eventType\":\"" + NotificationConstants.EVENT_TYPE_MEME_EMOJI_FINALS_SUBMITTED + "\"}");
   }
}
