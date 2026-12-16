package com.memecommerce.meme.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.request.DeleteMemeRequest;
import com.memecommerce.meme.port.usecase.request.GetMemeListRequest;
import com.memecommerce.meme.port.usecase.request.PatchMemeRequest;
import com.memecommerce.meme.port.usecase.response.CreateMemeResponse;
import com.memecommerce.meme.port.usecase.response.GetMemeListResponse;
import com.memecommerce.meme.port.usecase.response.GetMemeResponse;
import com.memecommerce.meme.port.usecase.response.PatchMemeResponse;
import com.memecommerce.meme.port.usecase.response.SoftDeleteMemeResponse;

public interface MemeApplicationServiceV1 {
  GetMemeResponse get(String id);
  PageResult<GetMemeListResponse> findList(GetMemeListRequest request);
  CreateMemeResponse create(CreateMemeRequest request);
  PatchMemeResponse patch(PatchMemeRequest request);
  SoftDeleteMemeResponse softDeleteOrRestore(DeleteMemeRequest request);
  void checkDuplicateName(String name);
}
