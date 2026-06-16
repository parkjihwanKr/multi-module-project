package com.memecommerce.emoji.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface EmojiQueryRepositoryV2 {
  Optional<EmojiPack> findById(String id);
  Map<String, EmojiPack> findByIds(Set<String> ids);
  Map<String, EmojiPack> findActivePacksByImageIds(Set<String> ids);
  PageResult<GetSummarizedEmojiResult> getSummaryPage(GetEmojiSummaryQuery query);
  int getMyEmojiTotalCount(String ownerSub);
}
