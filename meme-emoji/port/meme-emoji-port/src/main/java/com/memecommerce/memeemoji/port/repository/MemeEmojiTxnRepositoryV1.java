package com.memecommerce.memeemoji.port.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;

public interface MemeEmojiTxnRepositoryV1 {
  void createDraft(MemeEmojiPack memeEmojiPack, String catalogPayloadToJson);
}
