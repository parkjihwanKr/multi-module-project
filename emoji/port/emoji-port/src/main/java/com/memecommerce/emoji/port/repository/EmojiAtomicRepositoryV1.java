package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.Emoji;

public interface EmojiAtomicRepositoryV1 {
  void create(Emoji emoji);
}
