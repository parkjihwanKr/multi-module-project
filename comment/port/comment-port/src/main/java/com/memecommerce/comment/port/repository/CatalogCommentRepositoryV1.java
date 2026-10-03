package com.memecommerce.comment.port.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.command.DeleteCatalogCommentCommand;
import com.memecommerce.comment.port.usecase.command.HideCatalogCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchCatalogCommentCommand;
import com.memecommerce.comment.port.usecase.command.RestoreCatalogCommentCommand;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import java.util.Optional;

public interface CatalogCommentRepositoryV1 {
  boolean catalogExists(String commerceCatalogId);
  void create(Comment comment);
  Optional<Comment> get(String id);
  PageResult<Comment> getPage(String commerceCatalogId, PageRequest pageRequest);
  PageResult<Comment> getReplies(String commentId, PageRequest pageRequest);
  Comment patch(PatchCatalogCommentCommand command);
  void hide(HideCatalogCommentCommand command);
  void restore(RestoreCatalogCommentCommand command);
  void deleteByAuthor(DeleteCatalogCommentCommand command);
}
