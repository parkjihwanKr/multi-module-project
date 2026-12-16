package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import java.time.Instant;
import java.util.Locale;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SendEmojiPackCommand {
  private final String recipientSub;
  private final String senderSub;
  private final String emojiPackId;
  private final String emojiPackName;
  private final String status;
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

  private static final String EMOJI_PACK_REVIEW_DECISION = "EMOJI_PACK_REVIEW_DECISION";
  public static final String EMOJI_PACK_REVIEW = "emoji-pack:review:";
  @Builder
  private SendEmojiPackCommand(
      String recipientSub, String senderSub, String emojiPackId,
      String emojiPackName, String status, NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType, NotificationChannel channel,
      NotificationSeverity severity, String title, String message,
      String templateCode, String dedupeKey, String metadataJson, String payloadJson) {
    this.recipientSub = recipientSub;
    this.senderSub = senderSub;
    this.emojiPackId = emojiPackId;
    this.emojiPackName = emojiPackName;
    this.status = status;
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

  public static SendEmojiPackCommand of(
      String recipientSub, String senderSub, String emojiPackId, String emojiPackName,
      String emojiPackStatus, String title, String approveEmojiPackMessage, String approveEmojiPackPayloadJson){
    return SendEmojiPackCommand.builder()
        .recipientSub(recipientSub)
        .senderSub(senderSub)
        .emojiPackId(emojiPackId)
        .emojiPackName(emojiPackName)
        .status(emojiPackStatus)
        .audienceType(NotificationAudienceType.OWNER)
        .senderAudienceType(NotificationAudienceType.ADMIN)
        .channel(NotificationChannel.IN_APP)
        .severity(NotificationSeverity.NORMAL)
        .title(title)
        .message(approveEmojiPackMessage)
        .templateCode(EMOJI_PACK_REVIEW_DECISION)
        .dedupeKey(EMOJI_PACK_REVIEW+ ":" + emojiPackId + ":" + emojiPackStatus)
        .payloadJson(approveEmojiPackPayloadJson)
        .build();
  }

  public static Notification toNotification(Instant now, SendEmojiPackCommand command) {
    return NotificationFactory.of(
        now,
        NotificationConstants.SOURCE_DOMAIN_EMOJI,
        NotificationConstants.SOURCE_AGGREGATE_TYPE_EMOJI_PACK,
        command.getEmojiPackId(),
        resolveEventType(command.getStatus()),
        NotificationConstants.CATEGORY_EMOJI_PACK_REVIEW,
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

  private static String resolveEventType(String status) {
    if (status != null && "ACTIVE".equals(status.trim().toUpperCase(Locale.ROOT))) {
      return NotificationConstants.EVENT_TYPE_EMOJI_PACK_APPROVED;
    }
    return NotificationConstants.EVENT_TYPE_EMOJI_PACK_REJECTED;
  }
}
