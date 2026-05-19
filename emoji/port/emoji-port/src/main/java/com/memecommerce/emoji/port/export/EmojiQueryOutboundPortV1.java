package com.memecommerce.emoji.port.export;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiImageSummarySnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface EmojiQueryOutboundPortV1 {
  EmojiPackSnapshot getById(String id);
  Map<String, EmojiPackSnapshot> getByIds(Set<String> ids);
  List<EmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(List<String> ids);
}
