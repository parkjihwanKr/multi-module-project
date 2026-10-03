package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;

public record CreateCatalogReplyRequest(String sub, String parentCommentId, String content) {
  public CreateCatalogReplyRequest {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("parentCommentId", parentCommentId);
    ValidationAssert.requireNonBlank("content", content);
  }

  public static CreateCatalogReplyRequest of(String sub, String parentCommentId, String content) {
    return new CreateCatalogReplyRequest(sub, parentCommentId, content);
  }
}
