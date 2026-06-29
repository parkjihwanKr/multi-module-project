package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiSummaryResponse;

public interface GetMemeEmojiApplicationServiceV1 {
  GetMemeEmojiResponse get(GetMemeEmojiRequest request);
  PageResult<GetMemeEmojiSummaryResponse> getSummaryPage(
      GetMemeEmojiSummaryPageRequest request);
}
