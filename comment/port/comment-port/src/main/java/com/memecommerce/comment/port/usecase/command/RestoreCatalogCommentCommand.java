package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.ValidationAssert;

public record RestoreCatalogCommentCommand(Comment comment) {
  public RestoreCatalogCommentCommand {
    ValidationAssert.requireNonNull("comment", comment);
  }
}
