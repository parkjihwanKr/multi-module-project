package com.memecommerce.memeemoji.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface MemeEmojiQueryRepositoryV1 {
  Optional<MemeEmoji> findById(String id);
  Map<String, MemeEmoji> findByIds(Set<String> ids);
  PageResult<GetSummarizedMemeEmojiResult> getSummaries(GetSummarizedMemeEmojiQuery query);
}
