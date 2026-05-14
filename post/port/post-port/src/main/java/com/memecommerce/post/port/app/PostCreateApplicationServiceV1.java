package com.memecommerce.post.port.app;

import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;

public interface PostCreateApplicationServiceV1 {
  CreatePostResponse create(CreatePostRequest request);
}
