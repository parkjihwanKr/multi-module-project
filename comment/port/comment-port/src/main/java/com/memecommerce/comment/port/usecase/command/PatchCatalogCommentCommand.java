package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.ValidationAssert;

public record PatchCatalogCommentCommand(Comment comment, String content, Integer rating) {
  public PatchCatalogCommentCommand {
    ValidationAssert.requireNonNull("comment", comment);
    ValidationAssert.requireNonBlank("content", content);
    if (rating != null) ValidationAssert.requireRating("rating", rating);
  }
}
