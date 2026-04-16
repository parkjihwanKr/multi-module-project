package com.memecommerce.notifcation.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notifcation.port.service.NotificationQueryServiceV1;
import com.memecommerce.notifcation.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notifcation.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notifcation.port.usecase.response.GetNotificationResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationApplicationServiceImplV1 implements NotificationApplicationServiceV1 {

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final NotificationQueryServiceV1 notificationQueryService;
  @Override
  public GetNotificationResponse get(GetNotificationRequest request) {
    userQueryOutboundPort.getUserSnapshot(request.getSub());
    Notification notification = notificationQueryService.getById(request.getId());
    return GetNotificationResponse.from(notification);
  }

  @Override
  public PageResult<GetNotificationResponse> getMyPage(GetMyNotificationPageRequest request) {
    userQueryOutboundPort.getUserSnapshot(request.getSub());
    return notificationQueryService.getMyPage(request.getSub(), request.getPageRequest())
        .mapItems(GetNotificationResponse::from);
  }
}
