package com.memecommerce.post.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.usecase.request.GetSummarizedPostPageRequest;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetSummarizedPostResponse;

public interface PostGetApplicationServiceV1 {
  GetPostResponse get(String id);
  PageResult<GetSummarizedPostResponse> getSummarized(
      GetSummarizedPostPageRequest request);
}
