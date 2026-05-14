package com.memecommerce.post.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.request.GetSummarizedPostPageRequest;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetSummarizedPostResponse;

public interface PostApplicationServiceV1 {
  CreatePostResponse create(CreatePostRequest request);
  GetPostResponse get(String id);
  PageResult<GetSummarizedPostResponse> getSummarized(
      GetSummarizedPostPageRequest pageRequest);
}
