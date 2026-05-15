package com.memecommerce.post.port.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPostRequest {

  private final String id;
  private final String sub;
  private final String role;

  @Builder
  private GetPostRequest(String id, String sub, String role) {
    this.id = id;
    this.sub = sub;
    this.role = role;
  }

  public static GetPostRequest of(String id, String sub, String role) {
    return GetPostRequest.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .build();
  }
}
