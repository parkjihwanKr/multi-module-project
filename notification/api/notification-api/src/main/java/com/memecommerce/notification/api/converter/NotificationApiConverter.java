package com.memecommerce.notification.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.notification.api.dto.NotificationRequestDto.MarkReadListDto;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notification.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notification.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notification.port.usecase.request.MarkReadNotificationRequest;
import com.memecommerce.notification.port.usecase.request.SendBroadcastRequest;
import com.memecommerce.notification.api.dto.NotificationRequestDto.DeleteDto;
import com.memecommerce.notification.api.dto.NotificationRequestDto.SendBroadcastDto;
import java.time.Instant;

public final class NotificationApiConverter {
  private NotificationApiConverter() {}

  public static GetNotificationRequest toGetRequest(String sub, String id){
    return GetNotificationRequest.of(sub, id);
  }

  public static GetMyNotificationPageRequest toGetMyPageRequest(String sub, PageRequest pageRequest) {
    return GetMyNotificationPageRequest.of(sub, pageRequest);
  }

  public static MarkReadNotificationRequest toMarkReadNotificationListRequest(String sub, MarkReadListDto dto){
    return MarkReadNotificationRequest.of(sub, dto.getIdList());
  }

  public static DeleteNotificationRequest toDeleteRequest(DeleteDto dto, String sub){
    return DeleteNotificationRequest.of(
        dto.getIdList(),
        sub,
        trimToNull(dto.getReason()),
        parseInstant(dto.getRequestedAt(), "requestedAt"),
        trimToNull(dto.getIdempotencyKey())
    );
  }

  public static SendBroadcastRequest toSendBroadcastRequest(SendBroadcastDto dto, String sub){
    NotificationAudienceType audienceType = NotificationAudienceType.from(dto.getAudienceType());
    String targetKey = normalizeTargetKey(dto.getTargetKey(), audienceType);

    return SendBroadcastRequest.of(
        sub,
        dto.getTitle(),
        dto.getMessage(),
        NotificationChannel.from(dto.getChannel()),
        audienceType,
        targetKey,
        dto.getBroadcastId(),
        NotificationSeverity.from(dto.getSeverity()),
        dto.getTemplateCode(),
        dto.getDedupeKey(),
        dto.getMetadataJson(),
        dto.getPayloadJson(),
        parseInstant(dto.getScheduledAt(), "scheduledAt"),
        parseInstant(dto.getExpiresAt(), "expiresAt")
    );
  }

  private static String normalizeTargetKey(String targetKey, NotificationAudienceType audienceType) {
    String normalized = trimToNull(targetKey);
    if (normalized != null) return normalized;
    return audienceType == null ? null : audienceType.getValue();
  }

  private static Instant parseInstant(String value, String fieldName) {
    String normalized = trimToNull(value);
    if (normalized == null) return null;
    try {
      return Instant.parse(normalized);
    } catch (Exception e) {
      throw new IllegalArgumentException(fieldName + " must be ISO-8601 instant");
    }
  }

  private static String trimToNull(String value) {
    if (value == null) return null;
    String normalized = value.trim();
    return normalized.isEmpty() ? null : normalized;
  }
}
