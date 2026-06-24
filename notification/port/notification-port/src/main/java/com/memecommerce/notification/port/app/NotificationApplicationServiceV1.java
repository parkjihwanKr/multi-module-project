package com.memecommerce.notification.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notification.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notification.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notification.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notification.port.usecase.request.SendBroadcastRequest;
import com.memecommerce.notification.port.usecase.response.GetNotificationResponse;
import com.memecommerce.notification.port.usecase.response.SendBroadcastResponse;

public interface NotificationApplicationServiceV1 {
  GetNotificationResponse get(GetNotificationRequest request);
  PageResult<GetNotificationResponse> getSummaryPage(GetMyNotificationPageRequest request);
  void delete(DeleteNotificationRequest request);
  SendBroadcastResponse send(SendBroadcastRequest request);
}
