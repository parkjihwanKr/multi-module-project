package com.memecommerce.memeemoji.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import java.time.Instant;

public interface MemeEmojiAtomicRepositoryV1 {
  void createDraft(MemeEmoji memeEmoji);
  MemeEmoji approve(String id, Instant now);
  MemeEmoji reject(RejectMemeEmojiDraftCommand command, Instant now);
  MemeEmoji create(CreateMemeEmojiCommand command, Instant now);
}
