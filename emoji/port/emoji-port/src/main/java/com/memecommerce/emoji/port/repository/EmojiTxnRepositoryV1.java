package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import java.time.Instant;

public interface EmojiTxnRepositoryV1 {
  void create(EmojiPack emojiPack, String catalogPayload, Instant now);
}
