package com.memecommerce.memeemoji.port.export.service;

import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiImageSummarySnapshot;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface MemeEmojiQueryOutboundPortV1 {
  MemeEmojiPackSnapshot getSnapshotById(String id);
  Map<String, MemeEmojiPackSnapshot> getSnapshotsByIds(Set<String> ids);
  List<MemeEmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(List<String> ids);
  List<MemeEmojiPackSnapshot> getSnapshotsByUpdatedAtIndex();
  int getMyMemeEmojiTotalCount(String ownerSub);
}
