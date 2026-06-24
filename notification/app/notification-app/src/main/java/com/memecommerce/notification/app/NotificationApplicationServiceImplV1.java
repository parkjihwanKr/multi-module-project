package com.memecommerce.notification.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import com.memecommerce.notification.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notification.port.app.NotificationEventApplicationServiceV1;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.service.NotificationCommandServiceV1;
import com.memecommerce.notification.port.service.NotificationQueryServiceV1;
import com.memecommerce.notification.port.usecase.command.DeleteNotificationCommand;
import com.memecommerce.notification.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notification.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notification.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notification.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notification.port.usecase.request.SendBroadcastRequest;
import com.memecommerce.notification.port.usecase.response.GetNotificationResponse;
import com.memecommerce.notification.port.usecase.response.SendBroadcastResponse;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationApplicationServiceImplV1 implements NotificationApplicationServiceV1 {

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final NotificationQueryServiceV1 notificationQueryService;
  private final NotificationCommandServiceV1 notificationCommandService;
  private final NotificationEventApplicationServiceV1 notificationEventApplicationService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public GetNotificationResponse get(GetNotificationRequest request) {
    userQueryOutboundPort.getUserSnapshot(request.getSub());
    Notification notification = getReadableNotificationOrThrow(request);

    boolean shouldMarkRead = notification.getReadAt() == null && !notification.isDeleted();
    if (shouldMarkRead) {
      notificationEventApplicationService.publishOutbox(
          PublishNotificationOutboxToQueueCommand.markRead(List.of(notification.getId())));
    }
    return GetNotificationResponse.from(notification, shouldMarkRead);
  }

  @Override
  public PageResult<GetNotificationResponse> getSummaryPage(
      GetMyNotificationPageRequest request) {
    userQueryOutboundPort.getUserSnapshot(request.getSub());
    return notificationQueryService.getMyPage(request.getSub(), request.getPageRequest())
        .mapItems(GetNotificationResponse::from);
  }

  @Override
  public void delete(DeleteNotificationRequest request) {
    // 1) 사용자 권한 검증
    userQueryOutboundPort.validateUserOrThrow(request.getSub());

    // 2) 삭제 커맨드 생성 및 soft delete 수행
    DeleteNotificationCommand command =
        DeleteNotificationCommand.of(
            request.getIdList(),
            request.getSub(),
            request.getReason(),
            request.getRequestedAt(),
            request.getIdempotencyKey());
    List<String> deletedIds = notificationCommandService.delete(command);
    if (deletedIds.isEmpty()) return;

    // 3) 삭제 후처리를 위한 outbox publish (1 id = 1 SQS message)
    notificationEventApplicationService.publishOutbox(
        PublishNotificationOutboxToQueueCommand.softDelete(deletedIds));
  }

  @Override
  public SendBroadcastResponse send(SendBroadcastRequest request) {
    userQueryOutboundPort.validateUserOrThrow(request.getSub());

    NotificationSnapshot snapshot =
        notificationCommandOutboundPort.sendBroadcast(SendBroadcastCommand.from(request));
    return SendBroadcastResponse.from(snapshot, request.getBroadcastId());
  }

  private Notification getReadableNotificationOrThrow(GetNotificationRequest request) {
    Notification notification = notificationQueryService.getById(request.getId());
    if (notification == null || notification.isDeleted()) {
      throw new NotificationCustomException(NotificationExceptionCode.NOT_FOUND);
    }

    String requesterSub = request.getSub();
    String targetKey = notification.getTargetKey();
    if (requesterSub == null
        || requesterSub.isBlank()
        || targetKey == null
        || targetKey.isBlank()
        || !requesterSub.trim().equals(targetKey.trim())) {
      throw new NotificationCustomException(NotificationExceptionCode.NOT_FOUND);
    }

    return notification;
  }
}
