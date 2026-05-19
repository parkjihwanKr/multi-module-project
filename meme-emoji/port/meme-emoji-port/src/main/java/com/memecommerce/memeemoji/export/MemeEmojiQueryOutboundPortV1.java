package com.memecommerce.memeemoji.export;

import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiImageSummarySnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface MemeEmojiQueryOutboundPortV1 {
  MemeEmojiSnapshot getSnapshotById(String id);
  Map<String, MemeEmojiSnapshot> getSnapshotsByIds(Set<String> ids);
  List<MemeEmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(List<String> ids);
}
