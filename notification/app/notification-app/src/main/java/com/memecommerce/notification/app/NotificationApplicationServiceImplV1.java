package com.memecommerce.notification.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import com.memecommerce.notification.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notification.port.service.NotificationCommandServiceV1;
import com.memecommerce.notification.port.service.NotificationQueryServiceV1;
import com.memecommerce.notification.port.usecase.command.DeleteNotificationCommand;
import com.memecommerce.notification.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notification.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notification.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notification.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notification.port.usecase.request.MarkReadNotificationRequest;
import com.memecommerce.notification.port.usecase.request.SendBroadcastRequest;
import com.memecommerce.notification.port.usecase.response.GetNotificationResponseV1;
import com.memecommerce.notification.port.usecase.response.GetNotificationResponseV2;
import com.memecommerce.notification.port.usecase.response.SendBroadcastResponse;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationApplicationServiceImplV1 implements NotificationApplicationServiceV1 {

  private final NotificationQueryServiceV1 notificationQueryService;
  private final NotificationCommandServiceV1 notificationCommandService;

  @Override
  public GetNotificationResponseV1 get(GetNotificationRequest request) {
    Notification notification = getReadableNotificationOrThrow(request);

    boolean shouldMarkRead = !notification.isRead() && !notification.isDeleted();
    return GetNotificationResponseV1.from(notification, shouldMarkRead);
  }

  @Override
  public PageResult<GetNotificationResponseV2> getSummaryPage(
      GetMyNotificationPageRequest request) {
    return notificationQueryService.getMyPage(request.getSub(), request.getPageRequest())
        .mapItems(GetNotificationResponseV2::from);
  }

  @Override
  public void delete(DeleteNotificationRequest request) {
    // 1) 사용자 권한 검증

    // 2) 삭제 커맨드 생성 및 soft delete 수행
    DeleteNotificationCommand command =
        DeleteNotificationCommand.of(
            request.getIdList(),
            request.getSub(),
            request.getReason(),
            request.getRequestedAt(),
            request.getIdempotencyKey());

    notificationCommandService.delete(command);
  }

  @Override
  public SendBroadcastResponse send(SendBroadcastRequest request) {

    NotificationSnapshot snapshot =
        notificationCommandService.sendBroadcast(SendBroadcastCommand.from(request));
    return SendBroadcastResponse.from(snapshot, request.getBroadcastId());
  }

  @Override
  public void markReadList(MarkReadNotificationRequest request) {

    Set<String> requestedIdSet = normalizeRequestedIdSet(request.getIdList());
    List<Notification> notifications = notificationQueryService.getByIdList(List.copyOf(requestedIdSet));

    if (notifications.size() != requestedIdSet.size()
        || notifications.stream().anyMatch(notification -> !isReadableBy(notification, request.getSub()))) {
      throw new NotificationCustomException(NotificationExceptionCode.NOT_FOUND);
    }

    List<String> unreadIdList = notifications.stream()
        .filter(notification -> !notification.isRead())
        .map(Notification::getId)
        .toList();
    if (!unreadIdList.isEmpty()) {
      notificationCommandService.markReadList(unreadIdList);
    }
  }

  private static Set<String> normalizeRequestedIdSet(List<String> idList) {
    if (idList == null || idList.isEmpty()) {
      throw new NotificationCustomException(NotificationExceptionCode.NOT_FOUND);
    }

    Set<String> idSet = new LinkedHashSet<>();
    for (String id : idList) {
      if (id == null || id.isBlank()) {
        throw new NotificationCustomException(NotificationExceptionCode.NOT_FOUND);
      }
      idSet.add(id.trim());
    }
    return idSet;
  }

  private static boolean isReadableBy(Notification notification, String sub) {
    return notification != null
        && !notification.isDeleted()
        && notification.getTargetKey() != null
        && notification.getTargetKey().trim().equals(sub.trim());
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
