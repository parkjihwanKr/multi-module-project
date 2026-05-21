package com.memecommerce.emoji.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackSummaryPageRequest;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiPackResponse;

public interface GetEmojiApplicationServiceV1 {
  GetEmojiPackResponse get(GetEmojiPackRequest request);
  PageResult<GetSummarizedEmojiPackResponse> getSummaryPage(
      GetEmojiPackSummaryPageRequest request);
}
