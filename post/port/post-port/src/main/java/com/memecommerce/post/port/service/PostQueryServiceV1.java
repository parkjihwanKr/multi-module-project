package com.memecommerce.post.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;

public interface PostQueryServiceV1 {
  Post get(String id);
  PageResult<Post> getSummarized(GetSummarizedPostPageQuery query);
}
