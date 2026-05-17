package com.memecommerce.comment.infra.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.factory.CommentFactory;
import com.memecommerce.comment.port.repository.CommentAtomicRepositoryV1;
import com.memecommerce.comment.port.service.CommentCommandServiceV1;
import com.memecommerce.comment.port.usecase.command.CreateCommentCommand;
import com.memecommerce.comment.port.usecase.command.CreateReplyCommand;
import com.memecommerce.comment.port.usecase.command.IncreaseReplyCountCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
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

  @Override
  public void softDelete(SoftDeleteCommentCommand command) {
    commentAtomicRepository.softDelete(command, getNow());
  }

  @Override
  public Comment patch(PatchCommentCommand command) {
    return commentAtomicRepository.patch(command, getNow());
  }

  @Override
  public Comment createReply(CreateReplyCommand command) {
    Comment reply = factory.replyOf(
        command.getSub(),
        command.getPostId(),
        command.getParentCommentId(),
        command.getRootCommentId(),
        command.getContent(),
        getNow());
    commentAtomicRepository.createReply(reply);
    return reply;
  }

  @Override
  public void increaseReplyCount(IncreaseReplyCountCommand command) {
    commentAtomicRepository.increaseReplyCount(command, getNow());
  }

  @Override
  public Comment patchReply(PatchReplyCommand command) {
    return commentAtomicRepository.patchReply(command, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
