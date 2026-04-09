package com.memecommerce.memeemoji.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;

public interface MemeEmojiCommandServiceV1 {
  MemeEmoji create(CreateMemeEmojiCommand command);
}
