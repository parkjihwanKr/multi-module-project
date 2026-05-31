package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommentPageRequest {
  private final String postId;
  private final String sub;
  private final String role;
  private final PageRequest<G> pageRequest;

  @Builder
  private GetCommentPageRequest(
      String postId,
      String sub,
      String role,
      PageRequest<G> pageRequest) {
    this.postId = ValidationAssert.requireNonBlank("postId", postId);
    this.sub = sub;
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.pageRequest = pageRequest == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : pageRequest;
  }

  public static GetCommentPageRequest of(
      String postId,
      String sub,
      String role,
      PageRequest<G> pageRequest) {
    return GetCommentPageRequest.builder()
        .postId(postId)
        .sub(sub)
        .role(role)
        .pageRequest(pageRequest)
        .build();
  }
}
