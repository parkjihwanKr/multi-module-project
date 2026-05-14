package com.memecommerce.post.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.repository.PostQueryRepositoryV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import com.memecommerce.post.port.usecase.request.GetSummarizedPostPageRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostQueryServiceImplV1 implements PostQueryServiceV1 {

  private final PostQueryRepositoryV1 postQueryRepository;

  @Override
  public Post get(String id) {
    return postQueryRepository.getById(id).orElseThrow();
  }

  @Override
  public PageResult<Post> getSummarized(GetSummarizedPostPageQuery query) {
    return postQueryRepository.findSummarizedPage(query);
  }
}
