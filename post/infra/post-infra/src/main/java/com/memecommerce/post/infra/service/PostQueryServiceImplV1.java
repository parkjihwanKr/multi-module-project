package com.memecommerce.post.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.repository.PostQueryRepositoryV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostQueryServiceImplV1 implements PostQueryServiceV1 {

  private final PostQueryRepositoryV1 postQueryRepository;

  @Override
  public Post get(String id) {
    return postQueryRepository.findById(id)
        .orElseThrow(() -> new PostCustomException(PostExceptionCode.NOT_FOUND));
  }

  @Override
  public List<Post> getPublicList() {
    return postQueryRepository.findPublicList();
  }

  @Override
  public PageResult<Post> getSummarized(GetSummarizedPostPageQuery query) {
    return postQueryRepository.findSummarizedPage(query);
  }
}
