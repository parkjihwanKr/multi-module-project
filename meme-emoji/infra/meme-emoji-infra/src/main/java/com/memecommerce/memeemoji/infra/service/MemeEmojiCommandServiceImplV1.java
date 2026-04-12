package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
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
  public MemeEmoji createDraft(CreateMemeEmojiDraftCommand command) {
    Instant now = Instant.now(clock);

    MemeEmoji memeEmoji = memeEmojiFactory.of(
        command.getOwnerSub(),
        command.getMemeId(),
        command.getEmojiId(),
        command.getName(),
        command.getDescription(),
        command.getDetails(),
        now);

    memeEmojiAtomicRepository.createDraft(memeEmoji);
    return memeEmoji;
  }

  @Override
  public MemeEmoji approve(String id) {
    Instant now = Instant.now(clock);
    return memeEmojiAtomicRepository.approve(id, now);
  }

  @Override
  public MemeEmoji reject(RejectMemeEmojiDraftCommand command) {
    Instant now = Instant.now(clock);
    return memeEmojiAtomicRepository.reject(command, now);
  }

  @Override
  public MemeEmoji create(CreateMemeEmojiCommand command) {
    Instant now = Instant.now(clock);
    return memeEmojiAtomicRepository.create(command, now);
  }
}
