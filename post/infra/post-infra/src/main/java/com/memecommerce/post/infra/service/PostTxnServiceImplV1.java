package com.memecommerce.post.infra.service;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.factory.PostFactory;
import com.memecommerce.post.port.repository.PostTxnRepositoryV1;
import com.memecommerce.post.port.service.PostTxnServiceV1;
import com.memecommerce.post.port.usecase.command.CreatePostCommand;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostTxnServiceImplV1 implements PostTxnServiceV1 {

  private final Clock clock;
  private final PostFactory factory;
  private final PostTxnRepositoryV1 postTxnRepository;

  @Override
  public Post create(CreatePostCommand command) {
    Post post = factory.of(
        command.getUserSub(), command.getTitle(), command.getContent(),
        command.getType(), command.getAccessLevel(), command.getImageKeyList(),
        command.getRepresentativeImageKey(), command.isPinned(), getNow(clock));
    postTxnRepository.create(post);
    return post;
  }

  @Override
  public void softDelete(SoftDeleteOrRestoreCommand command) {
    postTxnRepository.softDelete(command, getNow(clock));
  }

  @Override
  public void restore(SoftDeleteOrRestoreCommand command) {
    postTxnRepository.restore(command, getNow(clock));
  }

  @Override
  public Post patch(PatchPostCommand command) {
    return postTxnRepository.patch(command, getNow(clock));
  }

  private Instant getNow(Clock clock) {
    return Instant.now(clock);
  }
}