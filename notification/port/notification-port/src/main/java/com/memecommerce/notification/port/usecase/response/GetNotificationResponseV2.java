package com.memecommerce.notification.port.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.notification.domain.entity.Notification;
import lombok.Builder;
import lombok.Getter;

/** 알림 목록/모달 표시와 대상 화면 이동에 필요한 최소 응답 계약이다. */
@Getter
@Builder
public class GetNotificationResponseV2 {
  private final String id;
  private final String sourceDomain;
  private final String sourceAggregateType;
  private final String sourceAggregateId;
  private final String eventType;
  private final String category;
  private final String title;
  private final String message;
  private final String occurredAt;
  private final Boolean isRead;

  public static GetNotificationResponseV2 from(Notification notification) {
    if (notification == null) return null;
    return GetNotificationResponseV2.builder()
        .id(notification.getId())
        .sourceDomain(notification.getSourceDomain())
        .sourceAggregateType(notification.getSourceAggregateType())
        .sourceAggregateId(notification.getSourceAggregateId())
        .eventType(notification.getEventType())
        .category(notification.getCategory())
        .title(notification.getTitle())
        .message(notification.getMessage())
        .occurredAt(UseCaseSupport.isoInstant(notification.getOccurredAt()))
        .isRead(notification.isRead())
        .build();
  }
}
