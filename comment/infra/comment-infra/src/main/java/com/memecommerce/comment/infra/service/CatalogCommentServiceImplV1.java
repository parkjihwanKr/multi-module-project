package com.memecommerce.comment.infra.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.domain.factory.CommentFactory;
import com.memecommerce.comment.port.repository.CatalogCommentRepositoryV1;
import com.memecommerce.comment.port.service.CatalogCommentServiceV1;
import com.memecommerce.comment.port.usecase.command.*;
import com.memecommerce.comment.port.usecase.request.*;
import com.memecommerce.comment.port.usecase.response.CatalogCommentResponse;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.utils.ProfanityFilter;
import java.time.Clock;

public final class CatalogCommentServiceImplV1 implements CatalogCommentServiceV1 {
  private final CatalogCommentRepositoryV1 repository;
  private final CommentFactory factory;
  private final ProfanityFilter profanityFilter;
  private final Clock clock;

  public CatalogCommentServiceImplV1(CatalogCommentRepositoryV1 repository,
      CommentFactory factory, ProfanityFilter profanityFilter, Clock clock) {
    this.repository = repository;
    this.factory = factory;
    this.profanityFilter = profanityFilter;
    this.clock = clock;
  }

  @Override
  public CatalogCommentResponse create(CreateCatalogCommentRequest request) {
    validateContent(request.content());
    requireCatalog(request.commerceCatalogId());
    Comment comment = factory.catalogOf(request.sub(), request.commerceCatalogId(),
        request.content(), request.rating(), clock.instant());
    repository.create(comment);
    return CatalogCommentResponse.from(comment);
  }

  @Override
  public CatalogCommentResponse reply(CreateCatalogReplyRequest request) {
    validateContent(request.content());
    Comment parent = catalogComment(request.parentCommentId());
    requireCatalog(parent.getCommerceCatalogId());
    if (parent.getParentCommentId() != null || !"VISIBLE".equals(parent.getModerationStatus()))
      throw new CommentCustomException(CommentExceptionCode.CATALOG_COMMENT_FORBIDDEN);
    Comment reply = factory.catalogReplyOf(request.sub(), parent,
        request.content(), clock.instant());
    repository.create(reply);
    return CatalogCommentResponse.from(reply);
  }

  @Override
  public PageResult<CatalogCommentResponse> getPage(GetCatalogCommentPageRequest request) {
    return repository.getPage(request.commerceCatalogId(), request.pageRequest())
        .mapItems(CatalogCommentResponse::from);
  }

  @Override
  public PageResult<CatalogCommentResponse> getReplies(GetCatalogReplyPageRequest request) {
    Comment parent = catalogComment(request.parentCommentId());
    if (parent.getParentCommentId() != null)
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    return repository.getReplies(request.parentCommentId(), request.pageRequest())
        .mapItems(CatalogCommentResponse::from);
  }

  @Override
  public CatalogCommentResponse patch(PatchCatalogCommentRequest request) {
    Comment comment = catalogComment(request.id());
    if (!request.sub().equals(comment.getUserSub()) ||
        !"VISIBLE".equals(comment.getModerationStatus()))
      throw new CommentCustomException(CommentExceptionCode.CATALOG_COMMENT_FORBIDDEN);
    if (request.rating() != null && comment.getParentCommentId() != null)
      throw new CommentCustomException(CommentExceptionCode.INVALID_RATING);
    String content = request.content() == null ? comment.getContent() : request.content();
    validateContent(content);
    return CatalogCommentResponse.from(repository.patch(
        new PatchCatalogCommentCommand(comment, content, request.rating())));
  }

  @Override
  public void deleteByAuthor(DeleteCatalogCommentRequest request) {
    Comment comment = catalogComment(request.getId());
    if (!request.getSub().equals(comment.getUserSub()))
      throw new CommentCustomException(CommentExceptionCode.CATALOG_COMMENT_FORBIDDEN);
    DeleteCatalogCommentCommand command = new DeleteCatalogCommentCommand(comment, request.getSub());
    repository.deleteByAuthor(command);
  }

  @Override
  public void hideForProfanity(HideCatalogCommentRequest request) {
    requireAdmin(request.role());
    Comment comment = catalogComment(request.id());
    if (!containsProhibitedContent(comment.getContent()))
      throw new CommentCustomException(CommentExceptionCode.MODERATION_CRITERIA_NOT_MET);
    HideCatalogCommentCommand command = new HideCatalogCommentCommand(comment, "PROFANITY");
    repository.hide(command);
  }

  @Override
  public void restoreAfterAppeal(RestoreCatalogCommentRequest request) {
    requireAdmin(request.role());
    Comment comment = catalogComment(request.id());
    if (containsProhibitedContent(comment.getContent()))
      throw new CommentCustomException(CommentExceptionCode.MODERATION_CRITERIA_NOT_MET);
    repository.restore(new RestoreCatalogCommentCommand(comment));
  }

  private void requireCatalog(String commerceCatalogId) {
    if (!repository.catalogExists(commerceCatalogId))
      throw new CommentCustomException(CommentExceptionCode.CATALOG_NOT_AVAILABLE);
  }

  private Comment catalogComment(String id) {
    Comment comment = repository.get(id)
        .orElseThrow(() -> new CommentCustomException(CommentExceptionCode.NOT_FOUND));
    if (comment.getCommerceCatalogId() == null)
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    return comment;
  }

  private void requireAdmin(String role) {
    if (!"ADMIN".equals(role))
      throw new CommentCustomException(CommentExceptionCode.CATALOG_COMMENT_FORBIDDEN);
  }

  private void validateContent(String content) {
    if (containsProhibitedContent(content))
      throw new CommentCustomException(CommentExceptionCode.INVALID_ARGUMENT,
          "댓글 내용에 비속어 또는 금지어가 포함되어 있습니다.");
  }

  private boolean containsProhibitedContent(String content) {
    return content != null && profanityFilter.contains(content);
  }
}
