package com.memecommerce.comment.infra.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.domain.factory.CommentFactory;
import com.memecommerce.comment.port.repository.CatalogCommentRepositoryV1;
import com.memecommerce.comment.port.usecase.request.CreateCatalogCommentRequest;
import com.memecommerce.comment.port.usecase.request.HideCatalogCommentRequest;
import com.memecommerce.comment.port.usecase.request.PatchCatalogCommentRequest;
import com.memecommerce.common.utils.ProfanityFilter;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CatalogCommentServiceImplV1Test {
  @Mock CatalogCommentRepositoryV1 repository;
  @Mock ProfanityFilter profanityFilter;
  private CatalogCommentServiceImplV1 service;
  private final Instant now = Instant.parse("2026-09-26T00:00:00Z");

  @BeforeEach
  void setUp() {
    service = new CatalogCommentServiceImplV1(repository, new CommentFactory(),
        profanityFilter, Clock.fixed(now, ZoneOffset.UTC));
  }

  @Test
  void authenticatedMemberCanRateWithoutUserLookup() {
    when(repository.catalogExists("PRODUCT#product-1")).thenReturn(true);

    var response = service.create(CreateCatalogCommentRequest.of(
        "member", "PRODUCT#product-1", "좋아요", 5));

    ArgumentCaptor<Comment> saved = ArgumentCaptor.forClass(Comment.class);
    verify(repository).create(saved.capture());
    assertEquals("member", saved.getValue().getUserSub());
    assertEquals(5, response.rating());
  }

  @Test
  void nonAdminCannotHideEvenWhenContentMatches() {
    CommentCustomException exception = assertThrows(CommentCustomException.class,
        () -> service.hideForProfanity(new HideCatalogCommentRequest("member", "USER", "c-1")));

    assertEquals(CommentExceptionCode.CATALOG_COMMENT_FORBIDDEN, exception.getCode());
    verify(repository, never()).hide(any());
  }

  @Test
  void lowRatingAloneCannotBeHidden() {
    Comment comment = new CommentFactory().catalogOf("member", "PRODUCT#product-1",
        "별로였어요", 1, now);
    when(repository.get(comment.getId())).thenReturn(Optional.of(comment));

    CommentCustomException exception = assertThrows(CommentCustomException.class,
        () -> service.hideForProfanity(new HideCatalogCommentRequest(
            "admin", "ADMIN", comment.getId())));

    assertEquals(CommentExceptionCode.MODERATION_CRITERIA_NOT_MET, exception.getCode());
    verify(repository, never()).hide(any());
  }

  @Test
  void replyCannotReceiveRating() {
    Comment parent = new CommentFactory().catalogOf("member", "PRODUCT#product-1",
        "원댓글", 4, now);
    Comment reply = new CommentFactory().catalogReplyOf("member", parent, "답글", now);
    when(repository.get(reply.getId())).thenReturn(Optional.of(reply));

    CommentCustomException exception = assertThrows(CommentCustomException.class,
        () -> service.patch(PatchCatalogCommentRequest.of(
            "member", reply.getId(), null, 5)));

    assertEquals(CommentExceptionCode.INVALID_RATING, exception.getCode());
    verify(repository, never()).patch(any());
  }
}
