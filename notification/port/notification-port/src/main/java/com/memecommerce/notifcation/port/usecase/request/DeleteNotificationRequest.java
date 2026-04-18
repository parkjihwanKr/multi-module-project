package com.memecommerce.notifcation.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notifcation.port.contract.NotificationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteNotificationRequest {

  private final List<String> idList;
  private final String sub;

  @Builder
  private DeleteNotificationRequest(List<String> idList, String sub){
    this.idList = NotificationAssert.requireIdList(idList);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
  }

  public static DeleteNotificationRequest of(List<String> idList, String sub){
    return DeleteNotificationRequest.builder()
        .idList(idList)
        .sub(sub)
        .build();
  }
}
