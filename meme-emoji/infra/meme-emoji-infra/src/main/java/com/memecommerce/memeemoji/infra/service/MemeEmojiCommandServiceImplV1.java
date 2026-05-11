package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;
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
    // 1) 현재 시각을 기록
    Instant now = Instant.now(clock);

    // 2) MemeEmoji 앤티티 초안 정의
    MemeEmoji memeEmoji = memeEmojiFactory.of(
        command.getOwnerSub(),
        command.getMemeId(),
        command.getEmojiId(),
        command.getEmojiIllustrator(),
        command.getName(),
        command.getDescription(),
        command.getDetails(),
        command.getAmount(),
        command.getPrice(),
        now);

    // 3) 생성된 초안을 저장
    memeEmojiAtomicRepository.createDraft(memeEmoji);

    // 4) 반환
    return memeEmoji;
  }

  @Override
  public MemeEmoji patch(PatchMemeEmojiCommand command) {
    // 1) 현재 시각 기준으로 patch update를 위임
    return memeEmojiAtomicRepository.patch(command, Instant.now(clock));
  }

  @Override
  public MemeEmoji approveDraft(ApproveMemeEmojiDraftCommand command) {
    // 1) 현재 시각 기준으로 초안 승인 update를 위임
    return memeEmojiAtomicRepository.approveDraft(command, Instant.now(clock));
  }

  @Override
  public MemeEmoji rejectDraft(RejectMemeEmojiDraftCommand command) {
    // 1) 현재 시각 기준으로 초안 반려 update를 위임
    return memeEmojiAtomicRepository.rejectDraft(command, Instant.now(clock));
  }

  @Override
  public MemeEmoji create(CreateMemeEmojiCommand command) {
    // 1) 현재 시각 기준으로 최종안 승인 대기 전환 update를 위임
    return memeEmojiAtomicRepository.create(command, Instant.now(clock));
  }

  @Override
  public MemeEmoji approveFinal(ApproveMemeEmojiFinalCommand command) {
    // 1) 현재 시각 기준으로 최종안 승인 update를 위임
    return memeEmojiAtomicRepository.approveFinal(command, Instant.now(clock));
  }

  @Override
  public MemeEmoji rejectFinal(RejectMemeEmojiFinalCommand command) {
    // 1) 현재 시각 기준으로 final 반려 update를 위임
    return memeEmojiAtomicRepository.rejectFinal(command, Instant.now(clock));
  }

  @Override
  public void softDelete(DeleteMemeEmojiCommand command){
    memeEmojiAtomicRepository.softDelete(command, Instant.now(clock));
  }

  @Override
  public void restore(DeleteMemeEmojiCommand command) {
    memeEmojiAtomicRepository.restore(command, Instant.now(clock));
  }
}
