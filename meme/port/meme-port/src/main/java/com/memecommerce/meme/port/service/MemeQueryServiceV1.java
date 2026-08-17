package com.memecommerce.meme.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.port.usecase.query.GetMemeListQuery;

public interface MemeQueryServiceV1 {
  PageResult<Meme> findList(GetMemeListQuery request);
  Meme get(String id);
  void assertNameNotDuplicated(String name);
}
