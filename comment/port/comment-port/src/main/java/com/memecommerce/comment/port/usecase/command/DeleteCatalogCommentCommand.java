package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.ValidationAssert;

public record DeleteCatalogCommentCommand(Comment comment, String sub) {
  public DeleteCatalogCommentCommand {
    ValidationAssert.requireNonNull("comment", comment);
    ValidationAssert.requireNonBlank("sub", sub);
  }
}
