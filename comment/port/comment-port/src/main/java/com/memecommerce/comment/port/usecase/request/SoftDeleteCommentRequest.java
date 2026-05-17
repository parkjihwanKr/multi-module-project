package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteCommentRequest {
  private static final String DEFAULT_ROLE = "ROLE_USER";

  private final String id;
  private final String sub;
  private final String role;

  @Builder
  public SoftDeleteCommentRequest(String id, String sub, String role) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role == null || role.isBlank() ? DEFAULT_ROLE : role;
  }

  public static SoftDeleteCommentRequest of(
      String id, String sub, String role) {
    return SoftDeleteCommentRequest.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .build();
  }
}
