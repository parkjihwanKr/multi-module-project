package com.memecommerce.post.app;

import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.app.PostCreateApplicationServiceV1;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostApplicationServiceImplV1 implements PostApplicationServiceV1 {
  private final PostCreateApplicationServiceV1 createApplicationService;

  @Override
  public CreatePostResponse create(CreatePostRequest request) {
    return createApplicationService.create(request);
  }
}
