package com.memecommerce.memeemoji.infra.export.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.export.repository.MemeEmojiQueryOutboundDdbAdapterV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiImageSummarySnapshot;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiQueryOutboundPortImplV1 implements MemeEmojiQueryOutboundPortV1 {

  private final MemeEmojiQueryOutboundDdbAdapterV1 adapter;

  @Override
  public MemeEmojiPackSnapshot getSnapshotById(String id) {
    // 1) MemeEmojiPack 조회
    MemeEmojiPack memeEmojiPack
        = adapter.findById(id).orElseThrow(
            ()-> new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND));

    // 2) MemeEmojiPack 스냅샷 응답
    return MemeEmojiPackSnapshot.from(memeEmojiPack);
  }

  @Override
  public Map<String, MemeEmojiPackSnapshot> getSnapshotsByIds(Set<String> ids) {
    return adapter.findByIds(ids).values().stream()
        .collect(Collectors.toMap(MemeEmojiPack::getId, MemeEmojiPackSnapshot::from));
  }

  @Override
  public List<MemeEmojiPackSnapshot> getSnapshotsByUpdatedAtIndex() {
    return null;
  }

  @Override
  public List<MemeEmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(
      List<String> ids){
    return MemeEmojiImageSummarySnapshot.listOf(
        adapter.findByIds(new HashSet<>(ids))
            .values()
            .stream()
            .toList());
  }

  @Override
  public int getMyMemeEmojiTotalCount(String ownerSub) {
    return adapter.getMyMemeEmojiTotalCount(ownerSub);
  }
}
