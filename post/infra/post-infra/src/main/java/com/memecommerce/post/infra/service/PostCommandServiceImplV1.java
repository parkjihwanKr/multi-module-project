package com.memecommerce.post.infra.service;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.factory.PostFactory;
import com.memecommerce.post.port.repository.PostAtomicRepositoryV1;
import com.memecommerce.post.port.service.PostCommandServiceV1;
import com.memecommerce.post.port.usecase.command.CreatePostCommand;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostCommandServiceImplV1 implements PostCommandServiceV1 {

  private final Clock clock;
  private final PostFactory factory;
  private final PostAtomicRepositoryV1 postAtomicRepository;

  @Override
  public Post create(CreatePostCommand command){
    // 1) 포스트 조립
    Post post = factory.of(
        command.getUserSub(), command.getTitle(), command.getContent(),
        command.getType(), command.getAccessLevel(), command.getImageKeyList(),
        command.getRepresentativeImageKey(), command.isPinned(), getNow(clock));

    // 2) 포스트 저장
    postAtomicRepository.create(post);

    // 3) 최종 반환
    return post;
  }

  @Override
  public void softDelete(SoftDeleteOrRestoreCommand command){
    // softDelete 요청
    postAtomicRepository.softDelete(command, getNow(clock));
  }

  @Override
  public void restore(SoftDeleteOrRestoreCommand command) {
    // softDelete 되어 있는 Post 복구 요청
    postAtomicRepository.restore(command, getNow(clock));
  }

  @Override
  public Post patch(PatchPostCommand command){
    return postAtomicRepository.patch(command, getNow(clock));
  }

  private Instant getNow(Clock clock){
    return Instant.now(clock);
  }
}
