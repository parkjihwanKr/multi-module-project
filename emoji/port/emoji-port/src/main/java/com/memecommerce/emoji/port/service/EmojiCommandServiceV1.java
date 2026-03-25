package com.memecommerce.emoji.port.service;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiCommand;

public interface EmojiCommandServiceV1 {
  Emoji create(CreateEmojiCommand command);
}
