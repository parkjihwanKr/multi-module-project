package com.memecommerce.notification.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MarkReadNotificationRequest {
  private final String sub;
  private final List<String> idList;

  @Builder
  private MarkReadNotificationRequest(String sub, List<String> idList) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    if (idList == null || idList.isEmpty())
      throw new NotificationCustomException(NotificationExceptionCode.NOT_FOUND);
    this.idList = idList;
  }

  public static MarkReadNotificationRequest of(String sub, List<String> idList) {
    return MarkReadNotificationRequest.builder()
        .sub(sub)
        .idList(idList)
        .build();
  }
}
