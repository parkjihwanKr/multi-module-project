package com.memecommerce.notification.api;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.notifcation.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notifcation.port.usecase.request.GetNotificationRequest;

public final class NotificationApiConverter {
  private NotificationApiConverter() {}

  public static GetNotificationRequest toGetRequest(String sub, String id){
    return GetNotificationRequest.of(sub, id);
  }

  public static GetMyNotificationPageRequest toGetMyPageRequest(String sub, PageRequest pageRequest) {
    return GetMyNotificationPageRequest.of(sub, pageRequest);
  }
}
