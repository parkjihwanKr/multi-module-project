package com.memecommerce.post.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import java.util.List;

public interface PostQueryServiceV1 {
  Post get(String id);
  List<Post> getPublicList();
  PageResult<Post> getSummarized(GetSummarizedPostPageQuery query);
}
