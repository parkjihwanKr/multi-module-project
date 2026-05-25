package com.memecommerce.memeemoji.infra.export;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiImageSummarySnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiQueryOutboundPortImplV1 implements MemeEmojiQueryOutboundPortV1 {

  private final MemeEmojiQueryRepositoryV1 queryRepository;

  @Override
  public MemeEmojiSnapshot getSnapshotById(String id) {
    // 1) MemeEmojiPack 議고쉶
    MemeEmojiPack memeEmojiPack = queryRepository.findById(id).orElseThrow(
        ()-> new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND));

    // 2) MemeEmojiPack ?ㅻ깄???묐떟
    return MemeEmojiSnapshot.from(memeEmojiPack);
  }

  @Override
  public Map<String, MemeEmojiSnapshot> getSnapshotsByIds(Set<String> ids) {
    return queryRepository.findByIds(ids).values().stream()
        .collect(Collectors.toMap(MemeEmojiPack::getId, MemeEmojiSnapshot::from));
  }

  @Override
  public List<MemeEmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(List<String> ids){
    return null;
  }
}
