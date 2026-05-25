package com.memecommerce.memeemoji.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;

public interface MemeEmojiQueryServiceV1 {
  MemeEmojiPack getById(String id);
  PageResult<GetSummarizedMemeEmojiResult> getSummaries(
      GetSummarizedMemeEmojiQuery query);
}
