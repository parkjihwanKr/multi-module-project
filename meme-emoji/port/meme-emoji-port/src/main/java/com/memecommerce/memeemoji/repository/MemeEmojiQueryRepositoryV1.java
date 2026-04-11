package com.memecommerce.memeemoji.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;
import java.util.Optional;

public interface MemeEmojiQueryRepositoryV1 {
  Optional<MemeEmoji> findById(String id);
  PageResult<GetSummarizedMemeEmojiResult> getSummaries(GetSummarizedMemeEmojiQuery query);
}
