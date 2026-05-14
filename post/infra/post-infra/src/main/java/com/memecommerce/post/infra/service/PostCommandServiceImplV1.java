package com.memecommerce.post.infra.service;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.factory.PostFactory;
import com.memecommerce.post.port.repository.PostAtomicRepositoryV1;
import com.memecommerce.post.port.service.PostCommandServiceV1;
import com.memecommerce.post.port.usecase.command.CreatePostCommand;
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
    // 1) 현재 시간 조회
    Instant now = Instant.now(clock);

    // 2) 포스트 조립
    Post post = factory.of(
        command.getUserSub(), command.getTitle(), command.getContent(),
        command.getType(), command.getImageKeyList(), command.isPinned(), now);

    // 3) 포스트 저장
    postAtomicRepository.create(post);

    // 4) 최종 반환
    return post;
  }
}
