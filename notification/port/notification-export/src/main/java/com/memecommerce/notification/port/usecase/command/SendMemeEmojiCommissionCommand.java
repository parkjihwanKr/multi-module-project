package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SendMemeEmojiCommissionCommand {
  private final String recipientSub;
  private final String senderSub;
  private final String memeEmojiId;
  private final String memeId;
  private final String memeName;
  private final String emojiId;
  private final String emojiName;
  private final String memeEmojiName;
  private final NotificationAudienceType audienceType;
  private final NotificationAudienceType senderAudienceType;
  private final NotificationChannel channel;
  private final NotificationSeverity severity;
  private final String title;
  private final String message;
  private final String templateCode;
  private final String dedupeKey;
  private final String metadataJson;
  private final String payloadJson;

  @Builder
  private SendMemeEmojiCommissionCommand(
      String recipientSub, String senderSub, String memeEmojiId,
      String memeId, String memeName, String emojiId, String emojiName,
      String memeEmojiName, NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType, NotificationChannel channel,
      NotificationSeverity severity, String title, String message,
      String templateCode, String dedupeKey, String metadataJson, String payloadJson) {
    this.recipientSub = recipientSub;
    this.senderSub = senderSub;
    this.memeEmojiId = memeEmojiId;
    this.memeId = memeId;
    this.memeName = memeName;
    this.emojiId = emojiId;
    this.emojiName = emojiName;
    this.memeEmojiName = memeEmojiName;
    this.audienceType = audienceType;
    this.senderAudienceType = senderAudienceType;
    this.channel = channel;
    this.severity = severity;
    this.title = title;
    this.message = message;
    this.templateCode = templateCode;
    this.dedupeKey = dedupeKey;
    this.metadataJson = metadataJson;
    this.payloadJson = payloadJson;
  }

  public static Notification toNotification(Instant now, SendMemeEmojiCommissionCommand command) {
    return NotificationFactory.of(
        now,
        NotificationConstants.SOURCE_DOMAIN_MEME_EMOJI,
        NotificationConstants.SOURCE_AGGREGATE_TYPE_MEME_EMOJI,
        command.getMemeEmojiId(),
        NotificationConstants.EVENT_TYPE_MEME_EMOJI_COMMISSION_REQUESTED,
        NotificationConstants.CATEGORY_MEME_EMOJI_COMMISSION,
        command.getAudienceType(),
        command.getSenderAudienceType(),
        command.getChannel(),
        command.getSeverity(),
        command.getRecipientSub(),
        command.getSenderSub(),
        command.getRecipientSub(),
        command.getTemplateCode(),
        command.getTitle(),
        command.getMessage(),
        command.getDedupeKey(),
        command.getMetadataJson(),
        command.getPayloadJson()
    );
  }
}
