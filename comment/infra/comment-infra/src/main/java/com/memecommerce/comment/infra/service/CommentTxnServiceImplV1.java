package com.memecommerce.comment.infra.service;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.factory.CommentFactory;
import com.memecommerce.comment.port.repository.CommentTxnRepositoryV1;
import com.memecommerce.comment.port.service.CommentTxnServiceV1;
import com.memecommerce.comment.port.usecase.command.CreateCommentCommand;
import com.memecommerce.comment.port.usecase.command.CreateReplyCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentTxnServiceImplV1 implements CommentTxnServiceV1 {
  private final Clock clock;
  private final CommentFactory factory;
  private final CommentTxnRepositoryV1 commentTxnRepository;

  @Override
  public Comment create(CreateCommentCommand command) {
    Comment comment = factory.of(
        command.getSub(), command.getPostId(), command.getContent(), getNow());
    commentTxnRepository.create(comment);
    return comment;
  }

  @Override
  public void deleteById(String id) {
    commentTxnRepository.deleteById(id);
  }

  @Override
  public void softDelete(SoftDeleteCommentCommand command) {
    commentTxnRepository.softDelete(command, getNow());
  }

  @Override
  public Comment patch(PatchCommentCommand command) {
    return commentTxnRepository.patch(command, getNow());
  }

  @Override
  public Comment createReply(CreateReplyCommand command) {
    Instant now = getNow();
    Comment reply = factory.replyOf(
        command.getSub(),
        command.getPostId(),
        command.getParentCommentId(),
        command.getRootCommentId(),
        command.getContent(),
        now);
    commentTxnRepository.createReplyAndIncreaseReplyCount(reply, now);
    return reply;
  }

  public void deleteReply(Comment reply) {
    commentTxnRepository.deleteReplyAndDecreaseReplyCount(reply, getNow());
  }

  @Override
  public Comment patchReply(PatchReplyCommand command) {
    return commentTxnRepository.patchReply(command, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
