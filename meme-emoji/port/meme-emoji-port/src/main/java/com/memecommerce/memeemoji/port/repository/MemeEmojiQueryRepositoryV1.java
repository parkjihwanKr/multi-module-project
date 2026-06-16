package com.memecommerce.memeemoji.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.port.usecase.result.GetSummarizedMemeEmojiResult;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface MemeEmojiQueryRepositoryV1 {
  Optional<MemeEmojiPack> findById(String id);
  Map<String, MemeEmojiPack> findByIds(Set<String> ids);
  PageResult<GetSummarizedMemeEmojiResult> getSummaries(GetSummarizedMemeEmojiQuery query);
  int getMyMemeEmojiTotalCount(String ownerSub);
}
