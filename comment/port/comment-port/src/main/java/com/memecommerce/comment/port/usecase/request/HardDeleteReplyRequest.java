package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class HardDeleteReplyRequest {

  private final String commentId;
  private final String replyId;
  private final String sub;
  private final String role;

  @Builder
  private HardDeleteReplyRequest(
      String commentId, String replyId, String sub, String role) {
    this.commentId = ValidationAssert.requireNonBlank("commentId", commentId);
    this.replyId = ValidationAssert.requireNonBlank("replyId", replyId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = ValidationAssert.requireNonBlank("role", role);
  }

  public static HardDeleteReplyRequest of(
      String commentId, String replyId, String sub, String role) {
    return HardDeleteReplyRequest.builder()
        .commentId(commentId)
        .replyId(replyId)
        .sub(sub)
        .role(role)
        .build();
  }
}
