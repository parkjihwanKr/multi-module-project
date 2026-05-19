package com.memecommerce.emoji.infra.export;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV2;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiQueryOutboundPortImplV1 implements EmojiQueryOutboundPortV1 {
  private final EmojiQueryRepositoryV2 emojiQueryRepository;

  @Override
  public EmojiSnapshot getById(String id){
    Emoji emoji = emojiQueryRepository.findById(id).orElseThrow(
        ()-> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND));
    return EmojiSnapshot.from(emoji);
  }

  @Override
  public Map<String, EmojiSnapshot> getByIds(Set<String> ids) {
    return emojiQueryRepository.findByIds(ids).values().stream()
        .collect(Collectors.toMap(Emoji::getId, EmojiSnapshot::from));
  }
}
