package com.memecommerce.emoji.infra.export;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV2;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiImageSummarySnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiQueryOutboundPortImplV1 implements EmojiQueryOutboundPortV1 {
  private final EmojiQueryRepositoryV2 emojiQueryRepository;

  @Override
  public EmojiPackSnapshot getById(String id){
    EmojiPack emojiPack = emojiQueryRepository.findById(id).orElseThrow(
        ()-> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND));
    return EmojiPackSnapshot.from(emojiPack);
  }

  @Override
  public Map<String, EmojiPackSnapshot> getByIds(Set<String> ids) {
    return emojiQueryRepository.findByIds(ids).values().stream()
        .collect(Collectors.toMap(EmojiPack::getId, EmojiPackSnapshot::from));
  }

  @Override
  public List<EmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(List<String> ids) {
    return null;
  }
}
