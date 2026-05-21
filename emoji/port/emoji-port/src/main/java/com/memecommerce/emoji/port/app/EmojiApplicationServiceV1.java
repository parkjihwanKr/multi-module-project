package com.memecommerce.emoji.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackSummaryPageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.SoftDeleteEmojiPackResponse;

public interface EmojiApplicationServiceV1 {
  CreateEmojiPackResponse create(CreateEmojiPackRequest request);
  GetEmojiPackResponse get(String id, String sub, String role);
  PageResult<GetSummarizedEmojiPackResponse> getSummaryPage(GetEmojiPackSummaryPageRequest request);
  PatchEmojiResponse patch(PatchEmojiRequest request);
  ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request);
  SoftDeleteEmojiPackResponse softDelete(SoftDeleteEmojiPackRequest request);
  PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request);
}
