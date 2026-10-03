package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.ValidationAssert;

public record HideCatalogCommentCommand(Comment comment, String reason) {
  public HideCatalogCommentCommand {
    ValidationAssert.requireNonNull("comment", comment);
    ValidationAssert.requireNonBlank("reason", reason);
  }
}
