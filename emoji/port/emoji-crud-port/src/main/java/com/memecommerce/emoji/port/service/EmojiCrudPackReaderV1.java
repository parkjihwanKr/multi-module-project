package com.memecommerce.emoji.port.service;

import com.memecommerce.emoji.domain.entity.EmojiPack;

public interface EmojiCrudPackReaderV1 {
  EmojiPack getById(String id);
}
