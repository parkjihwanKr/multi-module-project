package com.memecommerce.notifcation.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notifcation.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notifcation.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notifcation.port.usecase.request.SendBroadcastRequest;
import com.memecommerce.notifcation.port.usecase.response.GetNotificationResponse;
import com.memecommerce.notifcation.port.usecase.response.SendBroadcastResponse;

public interface NotificationApplicationServiceV1 {
  GetNotificationResponse get(GetNotificationRequest request);
  PageResult<GetNotificationResponse> getSummaryPage(GetMyNotificationPageRequest request);
  void delete(DeleteNotificationRequest request);
  SendBroadcastResponse send(SendBroadcastRequest request);
}
