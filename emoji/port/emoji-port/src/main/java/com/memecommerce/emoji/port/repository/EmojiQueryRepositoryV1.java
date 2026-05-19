package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import java.util.List;
import java.util.Optional;

@Deprecated
public interface EmojiQueryRepositoryV1 {
  Optional<EmojiPack> findById(String id);
  List<EmojiPack> findV1(GetSummarizedEmojiQuery query);
}
