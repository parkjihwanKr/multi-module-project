package com.memecommerce.meme.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.service.MemeQueryServiceV1;
import com.memecommerce.meme.port.usecase.query.GetMemeListQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeQueryServiceImplV1 implements MemeQueryServiceV1 {
  private final MemeQueryRepositoryV1 memeQueryRepository;

  @Override
  public PageResult<Meme> findList(GetMemeListQuery query) {
    return memeQueryRepository.findList(query);
  }

  // Route Path로 받는 id는 memeId
  @Override
  public Meme get(String memeId) {
    return memeQueryRepository.findById(memeId).orElseThrow(
        ()-> new MemeCustomException(MemeExceptionCode.NOT_FOUND));
  }

  @Override
  public void assertNameNotDuplicated(String name) {
    memeQueryRepository.assertNameNotDuplicated(name);
  }
}
