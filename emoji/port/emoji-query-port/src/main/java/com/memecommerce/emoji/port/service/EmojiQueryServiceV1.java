package com.memecommerce.emoji.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;

public interface EmojiQueryServiceV1 {
  EmojiPack getById(String id);
  PageResult<GetSummarizedEmojiResult> getSummaryPage(GetEmojiSummaryQuery query);
}
