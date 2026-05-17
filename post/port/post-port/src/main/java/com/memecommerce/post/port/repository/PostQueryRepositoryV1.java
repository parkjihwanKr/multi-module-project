package com.memecommerce.post.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import java.util.List;
import java.util.Optional;

public interface PostQueryRepositoryV1 {
  Optional<Post> findById(String id);
  List<Post> findPublicList();
  PageResult<Post> findSummarizedPage(GetSummarizedPostPageQuery query);
  boolean existById(String id);
}
