package com.memecommerce.emoji.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.GetSummarizedEmojiPageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiRequest;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.GetEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiResponse;

public interface EmojiApplicationServiceV1 {
  CreateEmojiResponse create(CreateEmojiRequest request);
  GetEmojiResponse get(String id);
  PageResult<GetSummarizedEmojiResponse> summarized(GetSummarizedEmojiPageRequest request);
  PatchEmojiResponse patch(PatchEmojiRequest request);
  ApproveEmojiResponse approve(ApproveEmojiRequest request);
  SoftDeleteEmojiResponse softDelete(SoftDeleteEmojiRequest request);
}
