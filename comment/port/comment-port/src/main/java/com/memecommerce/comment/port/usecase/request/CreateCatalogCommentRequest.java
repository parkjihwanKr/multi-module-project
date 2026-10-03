package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;

public record CreateCatalogCommentRequest(
    String sub, String commerceCatalogId, String content, int rating) {
  public CreateCatalogCommentRequest {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("commerceCatalogId", commerceCatalogId);
    ValidationAssert.requireNonBlank("content", content);
    ValidationAssert.requireRating("rating", rating);
  }

  public static CreateCatalogCommentRequest of(String sub, String commerceCatalogId,
      String content, int rating) {
    return new CreateCatalogCommentRequest(sub, commerceCatalogId, content, rating);
  }
}
