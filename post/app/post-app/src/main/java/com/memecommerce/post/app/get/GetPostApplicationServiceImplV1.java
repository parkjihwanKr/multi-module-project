package com.memecommerce.post.app.get;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.app.PostGetApplicationServiceV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import com.memecommerce.post.port.usecase.request.GetSummarizedPostPageRequest;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetSummarizedPostResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPostApplicationServiceImplV1 implements PostGetApplicationServiceV1 {

  private final PostQueryServiceV1 queryService;

  @Override
  public GetPostResponse get(String id){
    Post post = queryService.get(id);
    return GetPostResponse.from(post);
  }

  @Override
  public PageResult<GetSummarizedPostResponse> getSummarized(
      GetSummarizedPostPageRequest request) {
    PageResult<Post> postPageResult
        = queryService.getSummarized(GetSummarizedPostPageQuery.from(request));
    return GetSummarizedPostResponse.listOf(
        postPageResult.getItems(),
        postPageResult.getNextCursor(),
        postPageResult.isHasMore());
  }
}
