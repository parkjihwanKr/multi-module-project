package com.memecommerce.memeemoji.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.port.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.port.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.port.usecase.response.GetMemeEmojiSummaryResponse;

public interface GetMemeEmojiApplicationServiceV1 {
  GetMemeEmojiResponse get(GetMemeEmojiRequest request);
  PageResult<GetMemeEmojiSummaryResponse> getSummaryPage(
      GetMemeEmojiSummaryPageRequest request);
}
