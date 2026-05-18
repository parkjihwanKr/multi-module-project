package com.memecommerce.memeemoji.infra.export;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiQueryOutboundPortImplV1 implements MemeEmojiQueryOutboundPortV1 {

  private final MemeEmojiQueryRepositoryV1 queryRepository;

  @Override
  public MemeEmojiSnapshot getSnapshotById(String id) {
    // 1) memeEmoji 조회
    MemeEmoji memeEmoji = queryRepository.findById(id).orElseThrow(
        ()-> new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND));

    // 2) memeEmoji 스냅샷 응답
    return MemeEmojiSnapshot.from(memeEmoji);
  }
}
