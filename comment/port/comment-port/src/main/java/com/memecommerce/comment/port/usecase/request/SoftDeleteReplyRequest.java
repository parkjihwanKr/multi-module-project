package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteReplyRequest {
  private static final String DEFAULT_ROLE = "ROLE_USER";

  private final String id;
  private final String commentParentId;
  private final String sub;
  private final String role;

  @Builder
  public SoftDeleteReplyRequest(String id, String commentParentId, String sub, String role) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.commentParentId =
        ValidationAssert.requireNonBlank("commentParentId", commentParentId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role == null || role.isBlank() ? DEFAULT_ROLE : role;
  }

  public static SoftDeleteReplyRequest of(
      String id, String commentParentId, String sub, String role) {
    return SoftDeleteReplyRequest.builder()
        .id(id)
        .commentParentId(commentParentId)
        .sub(sub)
        .role(role)
        .build();
  }
}
