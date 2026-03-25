package com.memecommerce.emoji.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;

public interface EmojiQueryServiceV1 {
  Emoji get(String id);
  PageResult<GetSummarizedEmojiResult> summarized(GetSummarizedEmojiQuery query);
}
