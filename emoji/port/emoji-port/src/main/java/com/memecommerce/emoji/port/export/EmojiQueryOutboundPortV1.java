package com.memecommerce.emoji.port.export;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;

public interface EmojiQueryOutboundPortV1 {
  EmojiSnapshot getById(String id);
}
