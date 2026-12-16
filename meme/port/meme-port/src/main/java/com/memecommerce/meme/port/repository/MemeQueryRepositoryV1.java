package com.memecommerce.meme.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.port.usecase.query.GetMemeListQuery;
import java.util.Optional;

public interface MemeQueryRepositoryV1 {
  PageResult<Meme> findList(GetMemeListQuery query);
  Optional<Meme> findById(String id);
  void assertNameNotDuplicated(String name);
}
