package com.memecommerce.memeemoji.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;

public interface MemeEmojiCommandServiceV1 {
  MemeEmoji createDraft(CreateMemeEmojiDraftCommand command);
  MemeEmoji approve(String id);
  MemeEmoji reject(RejectMemeEmojiDraftCommand command);
  MemeEmoji create(CreateMemeEmojiCommand command);
}
