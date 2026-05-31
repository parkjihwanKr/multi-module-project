package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetReplyPageRequest {
  private final String commentId;
  private final String sub;
  private final String role;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetReplyPageRequest(
      String commentId,
      String sub,
      String role,
      PageRequest<G> pageRequest) {
    this.commentId = ValidationAssert.requireNonBlank("commentId", commentId);
    this.sub = sub;
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.pageRequest = pageRequest == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : pageRequest;
  }

  public static GetReplyPageRequest of(
      String commentId,
      String sub,
      String role,
      PageRequest<G> pageRequest) {
    return GetReplyPageRequest.builder()
        .commentId(commentId)
        .sub(sub)
        .role(role)
        .pageRequest(pageRequest)
        .build();
  }
}
