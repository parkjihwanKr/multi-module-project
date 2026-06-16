package com.memecommerce.memeemoji.infra.export;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiImageSummarySnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiQueryOutboundPortImplV1 implements MemeEmojiQueryOutboundPortV1 {

  private final MemeEmojiQueryRepositoryV1 queryRepository;

  @Override
  public MemeEmojiPackSnapshot getSnapshotById(String id) {
    // 1) MemeEmojiPack 조회
    MemeEmojiPack memeEmojiPack
        = queryRepository.findById(id).orElseThrow(
            ()-> new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND));

    // 2) MemeEmojiPack 스냅샷 응답
    return MemeEmojiPackSnapshot.from(memeEmojiPack);
  }

  @Override
  public Map<String, MemeEmojiPackSnapshot> getSnapshotsByIds(Set<String> ids) {
    return queryRepository.findByIds(ids).values().stream()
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
        queryRepository.findByIds(new HashSet<>(ids))
            .values()
            .stream()
            .toList());
  }

  @Override
  public int getMyMemeEmojiTotalCount(String ownerSub) {
    return queryRepository.getMyMemeEmojiTotalCount(ownerSub);
  }
}
