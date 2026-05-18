package com.memecommerce.memeemoji.export;

import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;

public interface MemeEmojiQueryOutboundPortV1 {
  MemeEmojiSnapshot getSnapshotById(String id);
}
