package com.memecommerce.notification.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetNotificationRequest {

  private final String sub;
  private final String id;

  @Builder
  private GetNotificationRequest(String sub, String id){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static GetNotificationRequest of(String sub, String id){
    return GetNotificationRequest.builder().sub(sub).id(id).build();
  }
}
