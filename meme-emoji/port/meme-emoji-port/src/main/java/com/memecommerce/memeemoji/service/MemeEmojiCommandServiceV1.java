package com.memecommerce.memeemoji.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiCommand;

public interface MemeEmojiCommandServiceV1 {
  MemeEmoji create(CreateMemeEmojiCommand command);
  MemeEmoji approve(String id);
  MemeEmoji reject(RejectMemeEmojiCommand command);
}
