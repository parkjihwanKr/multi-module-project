package com.memecommerce.comment.infra.validator;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.usecase.command.IncreaseReplyCountCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.comment.port.usecase.query.GetReplyPageQuery;
import java.time.Instant;

public class CommentValidator {
  public CommentValidator(){}

  public void validateGetCommentPage(GetCommentPageQuery query) {
    if (query == null || query.getPageRequest() == null)
      throw new CommentCustomException(
          CommentExceptionCode.VALIDATION_GET_COMMENT_PAGE_CONTEXT_REQUIRED);

    requireNonBlank(query.getPostId(), CommentExceptionCode.VALIDATION_POST_ID_REQUIRED);
  }

  public void validateGetReplyPage(GetReplyPageQuery query) {
    if (query == null || query.getPageRequest() == null)
      throw new CommentCustomException(
          CommentExceptionCode.VALIDATION_GET_COMMENT_PAGE_CONTEXT_REQUIRED);

    requireNonBlank(query.getCommentId(), CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
  }

  public void validateCreate(Comment comment) {
    if (comment == null)
      throw new CommentCustomException(CommentExceptionCode.VALIDATION_COMMENT_REQUIRED);

    requireNonBlank(comment.getId(), CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    if ((comment.getPostId() == null) == (comment.getCommerceCatalogId() == null))
      throw new CommentCustomException(CommentExceptionCode.INVALID_ARGUMENT);
    if (comment.getCommerceCatalogId() != null) {
      if (comment.getParentCommentId() == null &&
          (comment.getRating() == null || comment.getRating() < 1 || comment.getRating() > 5))
        throw new CommentCustomException(CommentExceptionCode.INVALID_ARGUMENT);
      if (comment.getParentCommentId() != null && comment.getRating() != null)
        throw new CommentCustomException(CommentExceptionCode.INVALID_ARGUMENT);
    }
    requireNonBlank(comment.getUserSub(), CommentExceptionCode.VALIDATION_USER_SUB_REQUIRED);
    requireNonBlank(comment.getContent(), CommentExceptionCode.VALIDATION_CONTENT_REQUIRED);
    requireNonNullInstant(comment.getCreatedAt());
    requireNonNullInstant(comment.getUpdatedAt());
  }

  public void validateId(String id){
    requireNonBlank(id, CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
  }

  public void validateIdAndNow(String id, Instant now){
    requireNonBlank(id, CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    validateNow(now);
  }

  public void validateNow(Instant now) {
    if (now == null)
      throw new CommentCustomException(CommentExceptionCode.VALIDATION_TIMESTAMP_REQUIRED);
  }

  public void validateSoftDelete(SoftDeleteCommentCommand command, Instant now){
    if (command == null)
      throw new CommentCustomException(
          CommentExceptionCode.VALIDATION_SOFT_DELETE_COMMAND_REQUIRED);

    requireNonBlank(command.getId(), CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    requireNonBlank(command.getContent(), CommentExceptionCode.VALIDATION_CONTENT_REQUIRED);
    requireNonNullInstant(now);
  }

  public void validatePatch(PatchCommentCommand command, Instant now) {
    if (command == null) {
      throw new CommentCustomException(CommentExceptionCode.VALIDATION_PATCH_COMMAND_REQUIRED);
    }
    requireNonBlank(command.getId(), CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    requireNonBlank(command.getContent(), CommentExceptionCode.VALIDATION_CONTENT_REQUIRED);
    requireNonNullInstant(now);
  }

  public void validatePatchReply(PatchReplyCommand command, Instant now) {
    if (command == null) {
      throw new CommentCustomException(CommentExceptionCode.VALIDATION_PATCH_COMMAND_REQUIRED);
    }
    requireNonBlank(command.getId(), CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    requireNonBlank(
        command.getCommentParentId(), CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    requireNonBlank(command.getContent(), CommentExceptionCode.VALIDATION_CONTENT_REQUIRED);
    requireNonNullInstant(now);
  }

  public void validateIncreaseReplyCount(
      IncreaseReplyCountCommand command, Instant now){
    if (command == null)
      throw new CommentCustomException(
          CommentExceptionCode.VALIDATION_INCREASE_REPLY_COUNT_COMMAND_REQUIRED);

    requireNonBlank(command.getCommentId(), CommentExceptionCode.VALIDATION_COMMENT_ID_REQUIRED);
    if (command.getIncrement() <= 0)
      throw new CommentCustomException(
          CommentExceptionCode.VALIDATION_REPLY_COUNT_INCREMENT_REQUIRED);

    requireNonNullInstant(now);
  }

  private static void requireNonBlank(String value, CommentExceptionCode code) {
    if (value == null || value.isBlank()) {
      throw new CommentCustomException(code);
    }
  }

  private static void requireNonNullInstant(Instant now){
    if (now == null)
      throw new CommentCustomException(CommentExceptionCode.VALIDATION_TIMESTAMP_REQUIRED);
  }
}
