package com.memecommerce.notifcation.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyNotificationPageRequest {

  private final String sub;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetMyNotificationPageRequest(String sub, PageRequest<G> pageRequest) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.pageRequest = pageRequest == null ? PageRequest.of(20, null) : pageRequest;
  }

  public static GetMyNotificationPageRequest of(String sub, PageRequest<G> pageRequest) {
    return GetMyNotificationPageRequest.builder()
        .sub(sub)
        .pageRequest(pageRequest)
        .build();
  }
}
