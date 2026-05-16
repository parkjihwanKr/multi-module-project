package com.memecommerce.comment.infra.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.factory.CommentFactory;
import com.memecommerce.comment.port.repository.CommentAtomicRepositoryV1;
import com.memecommerce.comment.port.service.CommentCommandServiceV1;
import com.memecommerce.comment.port.usecase.command.CreateCommentCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentCommandServiceImplV1 implements CommentCommandServiceV1 {
  private final Clock clock;
  private final CommentFactory factory;
  private final CommentAtomicRepositoryV1 commentAtomicRepository;

  @Override
  public Comment create(CreateCommentCommand command) {
    Comment comment = factory.of(
        command.getSub(), command.getPostId(), command.getContent(), getNow());
    commentAtomicRepository.create(comment);
    return comment;
  }

  @Override
  public void deleteById(String id) {
    commentAtomicRepository.deleteById(id);
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
