package com.memecommerce.notification.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.notifcation.port.usecase.request.DeleteNotificationRequest;
import com.memecommerce.notifcation.port.usecase.request.GetMyNotificationPageRequest;
import com.memecommerce.notifcation.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notification.api.dto.NotificationRequestDto.DeleteDto;

public final class NotificationApiConverter {
  private NotificationApiConverter() {}

  public static GetNotificationRequest toGetRequest(String sub, String id){
    return GetNotificationRequest.of(sub, id);
  }

  public static GetMyNotificationPageRequest toGetMyPageRequest(String sub, PageRequest pageRequest) {
    return GetMyNotificationPageRequest.of(sub, pageRequest);
  }

  public static DeleteNotificationRequest toDeleteRequest(DeleteDto dto, String sub){
    return DeleteNotificationRequest.of(dto.getIdList(), sub);
  }
}
