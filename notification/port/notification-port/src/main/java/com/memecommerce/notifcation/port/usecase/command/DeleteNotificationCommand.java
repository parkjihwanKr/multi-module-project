package com.memecommerce.notifcation.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notifcation.port.contract.NotificationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteNotificationCommand {

  private final List<String> idList;
  private final String sub;

  @Builder
  private DeleteNotificationCommand(List<String> idList, String sub){
    this.idList = NotificationAssert.requireIdList(idList);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
  }

  public static DeleteNotificationCommand of(List<String> idList, String sub){
    return DeleteNotificationCommand.builder()
        .idList(idList)
        .sub(sub)
        .build();
  }
}
