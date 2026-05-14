package com.memecommerce.post.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.app.PostCreateApplicationServiceV1;
import com.memecommerce.post.port.app.PostGetApplicationServiceV1;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.request.GetSummarizedPostPageRequest;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetSummarizedPostResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostApplicationServiceImplV1 implements PostApplicationServiceV1 {
  private final PostCreateApplicationServiceV1 createApplicationService;
  private final PostGetApplicationServiceV1 getApplicationService;
  @Override
  public CreatePostResponse create(CreatePostRequest request) {
    return createApplicationService.create(request);
  }

  @Override
  public GetPostResponse get(String id){
    return getApplicationService.get(id);
  }

  @Override
  public PageResult<GetSummarizedPostResponse> getSummarized(
      GetSummarizedPostPageRequest pageRequest) {
    return getApplicationService.getSummarized(pageRequest);
  }
}
