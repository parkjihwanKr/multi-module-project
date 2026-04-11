package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiCommandServiceImplV1 implements MemeEmojiCommandServiceV1 {
  private final Clock clock;
  private final MemeEmojiFactory memeEmojiFactory;
  private final MemeEmojiAtomicRepositoryV1 memeEmojiAtomicRepository;

  @Override
  public MemeEmoji create(CreateMemeEmojiDraftCommand command) {
    // 1) 시간 측정
    Instant now = Instant.now(clock);

    // 2) 밈모지 정의
    MemeEmoji memeEmoji = memeEmojiFactory.of(
        command.getOwnerSub(), command.getMemeId(), command.getEmojiId(),
        command.getName(), command.getDescription(), command.getDescription(), now);

    // 3) 저장 및 반환
    memeEmojiAtomicRepository.create(memeEmoji);
    return memeEmoji;
  }

  @Override
  public MemeEmoji approve(String id) {
    // 1) 시간 측정
    Instant now = Instant.now(clock);

    // 2) 수정 및 반환
    return memeEmojiAtomicRepository.approve(id, now);
  }

  @Override
  public MemeEmoji reject(RejectMemeEmojiDraftCommand command) {
    // 1) 시간 측정
    Instant now = Instant.now(clock);

    // 2) 수정 및 반환
    return memeEmojiAtomicRepository.reject(command, now);
  }
}
