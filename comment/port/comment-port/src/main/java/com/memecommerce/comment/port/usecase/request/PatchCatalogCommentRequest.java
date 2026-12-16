package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;

public record PatchCatalogCommentRequest(
    String sub, String id, String content, Integer rating) {
  public PatchCatalogCommentRequest {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("id", id);
    ValidationAssert.requireTrue(content != null || rating != null,
        "수정할 값을 하나 이상 입력해야 합니다.");
    if (content != null) ValidationAssert.requireNonBlank("content", content);
    if (rating != null) ValidationAssert.requireRating("rating", rating);
  }

  public static PatchCatalogCommentRequest of(String sub, String id,
      String content, Integer rating) {
    return new PatchCatalogCommentRequest(sub, id, content, rating);
  }
}
