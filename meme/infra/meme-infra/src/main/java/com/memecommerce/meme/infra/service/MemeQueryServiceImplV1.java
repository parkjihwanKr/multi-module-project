package com.memecommerce.meme.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.service.MemeQueryServiceV1;
import com.memecommerce.meme.port.usecase.query.GetMemeListQuery;
import com.memecommerce.meme.port.usecase.request.GetMemeListRequest;
import com.memecommerce.meme.port.usecase.response.GetMemeListResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeQueryServiceImplV1 implements MemeQueryServiceV1 {
  private final MemeQueryRepositoryV1 memeQueryRepository;

  @Override
  public PageResult<GetMemeListResponse> findList(GetMemeListRequest request) {
    GetMemeListQuery query = GetMemeListQuery.of(
        request.getStatus(),
        request.getOrder(),
        request.getPageRequest());

    PageResult<Meme> memePage = memeQueryRepository.findList(query);

    return memePage.mapItems(GetMemeListResponse::from);
  }
}
