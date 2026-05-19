package com.memecommerce.emoji.port.export;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import java.util.Map;
import java.util.Set;

public interface EmojiQueryOutboundPortV1 {
  EmojiSnapshot getById(String id);
  Map<String, EmojiSnapshot> getByIds(Set<String> ids);
}
