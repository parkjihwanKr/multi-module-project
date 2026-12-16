package com.memecommerce.notification.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notification.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notification.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notification.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notification.port.usecase.request.MarkReadNotificationRequest;
import com.memecommerce.notification.port.usecase.request.SendBroadcastRequest;
import com.memecommerce.notification.port.usecase.response.GetNotificationResponseV1;
import com.memecommerce.notification.port.usecase.response.GetNotificationResponseV2;
import com.memecommerce.notification.port.usecase.response.SendBroadcastResponse;

public interface NotificationApplicationServiceV1 {
  GetNotificationResponseV1 get(GetNotificationRequest request);
  PageResult<GetNotificationResponseV2> getSummaryPage(GetMyNotificationPageRequest request);
  void delete(DeleteNotificationRequest request);
  SendBroadcastResponse send(SendBroadcastRequest request);
  void markReadList(MarkReadNotificationRequest request);
}
