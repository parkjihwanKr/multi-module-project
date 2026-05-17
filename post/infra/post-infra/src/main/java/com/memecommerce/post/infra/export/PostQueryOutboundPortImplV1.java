package com.memecommerce.post.infra.export;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
import com.memecommerce.post.port.repository.PostQueryRepositoryV1;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostQueryOutboundPortImplV1 implements PostQueryOutboundPortV1 {

  private final PostQueryRepositoryV1 queryRepository;

  @Override
  public PostSnapshot getSnapshotById(String id) {
    // 1) 아이디로 게시글 조회
    Post post = queryRepository.findById(id).orElseThrow(
        ()-> new PostCustomException(PostExceptionCode.NOT_FOUND));

    // 2) Snapshot 형태로 응답 반환
    return PostSnapshot.from(post);
  }
}
