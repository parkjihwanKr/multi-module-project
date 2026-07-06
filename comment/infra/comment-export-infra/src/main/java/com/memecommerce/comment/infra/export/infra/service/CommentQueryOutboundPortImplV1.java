package com.memecommerce.comment.infra.export.infra.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.export.infra.repository.CommentQueryOutboundDdbAdapterV1;
import com.memecommerce.comment.port.export.service.CommentQueryOutboundPortV1;
import com.memecommerce.comment.port.export.snapshot.CommentSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentQueryOutboundPortImplV1 implements CommentQueryOutboundPortV1 {

  private final CommentQueryOutboundDdbAdapterV1 adapter;

  @Override
  public CommentSnapshot getSnapshotById(String id) {
    Comment comment = adapter.findById(id).orElseThrow(
        ()-> new CommentCustomException(CommentExceptionCode.NOT_FOUND));
    return CommentSnapshot.from(comment);
  }
}
