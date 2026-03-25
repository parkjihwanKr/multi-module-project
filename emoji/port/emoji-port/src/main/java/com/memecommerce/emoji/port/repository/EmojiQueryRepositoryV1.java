package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.port.usecase.query.GetSummarizedEmojiQuery;
import java.util.List;
import java.util.Optional;

@Deprecated
public interface EmojiQueryRepositoryV1 {
  Optional<Emoji> findById(String id);
  List<Emoji> findV1(GetSummarizedEmojiQuery query);
}
