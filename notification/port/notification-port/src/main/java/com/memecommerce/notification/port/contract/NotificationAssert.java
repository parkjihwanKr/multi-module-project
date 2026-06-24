package com.memecommerce.notification.port.contract;

import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import java.util.List;

public class NotificationAssert {
  private NotificationAssert(){}

  public static List<String> requireIdList(List<String> idList){
    if (idList == null || idList.isEmpty())
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "idList");
    return idList;
  }
}
