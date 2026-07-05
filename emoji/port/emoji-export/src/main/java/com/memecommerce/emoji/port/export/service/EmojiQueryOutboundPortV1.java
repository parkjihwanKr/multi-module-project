package com.memecommerce.emoji.port.export.service;

import com.memecommerce.emoji.port.export.snapshot.EmojiImageSummarySnapshot;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface EmojiQueryOutboundPortV1 {
  EmojiPackSnapshot getSnapshotById(String id);
  Map<String, EmojiPackSnapshot> getByIds(Set<String> ids);
  EmojiPackImageSnapshot getImageSnapshotById(String id);
  Map<String, EmojiPackImageSnapshot> getImageSnapshotsByIds(Set<String> ids);
  List<EmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(List<String> ids);
  List<EmojiPackSnapshot> getSnapshotsByUpdatedAtIndex();
  int getMyEmojiTotalCount(String ownerSub);
}
