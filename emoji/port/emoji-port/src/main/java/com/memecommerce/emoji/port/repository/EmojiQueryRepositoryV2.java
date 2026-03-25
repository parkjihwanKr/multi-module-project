package com.memecommerce.emoji.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.util.Optional;

public interface EmojiQueryRepositoryV2 {
  Optional<Emoji> findById(String id);
  PageResult<GetSummarizedEmojiResult> getSummaries(GetSummarizedEmojiQuery query);
}
