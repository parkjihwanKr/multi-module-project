package com.memecommerce.comment.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetCommentPageQuery {
  private final String postId;
  private final PageRequest pageRequest;

  @Builder
  private GetCommentPageQuery(String postId, PageRequest pageRequest) {
    this.postId = postId;
    this.pageRequest = pageRequest;
  }

  public static GetCommentPageQuery of(String postId, PageRequest pageRequest) {
    return GetCommentPageQuery.builder()
        .postId(postId)
        .pageRequest(pageRequest)
        .build();
  }
}
