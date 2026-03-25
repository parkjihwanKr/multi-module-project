package com.memecommerce.meme.port.service;

import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.request.DeleteMemeRequest;
import com.memecommerce.meme.port.usecase.request.PatchMemeRequest;
import com.memecommerce.meme.port.usecase.response.CreateMemeResponse;
import com.memecommerce.meme.port.usecase.response.PatchMemeResponse;
import com.memecommerce.meme.port.usecase.response.SoftDeleteMemeResponse;

public interface MemeCommandServiceV1 {
  CreateMemeResponse create(CreateMemeRequest request);
  PatchMemeResponse patch(PatchMemeRequest request);
  SoftDeleteMemeResponse softDeleteOrRestore(DeleteMemeRequest request);
}
