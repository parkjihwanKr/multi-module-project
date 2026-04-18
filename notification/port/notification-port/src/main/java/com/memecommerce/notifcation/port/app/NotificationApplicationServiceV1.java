package com.memecommerce.notifcation.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notifcation.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notifcation.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notifcation.port.usecase.response.GetNotificationResponse;

public interface NotificationApplicationServiceV1 {
  GetNotificationResponse get(GetNotificationRequest request);
  PageResult<GetNotificationResponse> getMyPage(GetMyNotificationPageRequest request);
  void delete(DeleteNotificationRequest request);
}
