package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class HardDeleteCommentRequest {

  private final String id;
  private final String sub;
  private final String role;

  @Builder
  private HardDeleteCommentRequest(
      String id, String sub, String role) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = ValidationAssert.requireNonBlank("role", role);
  }

  public static HardDeleteCommentRequest of(
      String id, String sub, String role) {
    return HardDeleteCommentRequest.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .build();
  }
}
