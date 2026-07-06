package com.memecommerce.post.infra.export.service;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.infra.export.repository.PostQueryOutboundDdbAdapterV1;
import com.memecommerce.post.port.export.service.PostQueryOutboundPortV1;
import com.memecommerce.post.port.export.snapshot.PostSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostQueryOutboundPortImplV1 implements PostQueryOutboundPortV1 {

  private final PostQueryOutboundDdbAdapterV1 adapter;

  @Override
  public PostSnapshot getSnapshotById(String id) {
    // 1) 아이디로 게시글 조회
    Post post = adapter.findById(id).orElseThrow(
        ()-> new PostCustomException(PostExceptionCode.NOT_FOUND));

    // 2) Snapshot 형태로 응답 반환
    return PostSnapshot.from(post);
  }
}
