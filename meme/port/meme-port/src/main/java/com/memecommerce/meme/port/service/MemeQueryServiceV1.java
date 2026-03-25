package com.memecommerce.meme.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.port.usecase.request.GetMemeListRequest;
import com.memecommerce.meme.port.usecase.response.GetMemeListResponse;

public interface MemeQueryServiceV1 {
  PageResult<GetMemeListResponse> findList(GetMemeListRequest request);
}
