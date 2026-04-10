package com.memecommerce.memeemoji.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import java.util.Optional;

public interface MemeEmojiQueryRepositoryV1 {
  Optional<MemeEmoji> findById(String id);
}
