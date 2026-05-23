package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiSummaryResponse;

public interface GetMemeEmojiApplicationServiceV1 {
  GetMemeEmojiResponse get(GetMemeEmojiRequest request);
  PageResult<GetMemeEmojiSummaryResponse> getSummaryPage(
      GetMemeEmojiSummaryPageRequest request);
}
