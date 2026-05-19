package com.memecommerce.comment.infra.export;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.export.CommentQueryOutboundPortV1;
import com.memecommerce.comment.port.repository.CommentQueryRepositoryV1;
import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentQueryOutboundPortImplV1 implements CommentQueryOutboundPortV1 {

  private final CommentQueryRepositoryV1 queryRepository;

  @Override
  public CommentSnapshot getSnapshotById(String id) {
    Comment comment = queryRepository.findById(id).orElseThrow(
        ()-> new CommentCustomException(CommentExceptionCode.NOT_FOUND));
    return CommentSnapshot.from(comment);
  }
}
