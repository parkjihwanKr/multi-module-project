package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.port.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiFinalCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiCommandServiceImplV1 implements MemeEmojiCommandServiceV1 {
  private final Clock clock;
  private final MemeEmojiFactory memeEmojiFactory;
  private final MemeEmojiAtomicRepositoryV1 memeEmojiAtomicRepository;

  @Override
  public MemeEmojiPack createDraft(CreateMemeEmojiDraftCommand command) {
    // 1) ?꾩옱 ?쒓컖??湲곕줉
    Instant now = Instant.now(clock);

    // 2) MemeEmojiPack ?ㅽ떚??珥덉븞 ?뺤쓽
    MemeEmojiPack memeEmojiPack = memeEmojiFactory.of(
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

    // 3) ?앹꽦??珥덉븞?????
    memeEmojiAtomicRepository.createDraft(memeEmojiPack);

    // 4) 諛섑솚
    return memeEmojiPack;
  }

  @Override
  public MemeEmojiPack patch(PatchMemeEmojiCommand command) {
    // 1) ?꾩옱 ?쒓컖 湲곗??쇰줈 patch update瑜??꾩엫
    return memeEmojiAtomicRepository.patch(command, Instant.now(clock));
  }

  @Override
  public MemeEmojiPack patchFinalImage(PatchMemeEmojiFinalImageCommand command) {
    return memeEmojiAtomicRepository.patchFinalImage(command, Instant.now(clock));
  }

  @Override
  public MemeEmojiPack approveDraft(ApproveMemeEmojiDraftCommand command) {
    // 1) ?꾩옱 ?쒓컖 湲곗??쇰줈 珥덉븞 ?뱀씤 update瑜??꾩엫
    return memeEmojiAtomicRepository.approveDraft(command, Instant.now(clock));
  }

  @Override
  public MemeEmojiPack rejectDraft(RejectMemeEmojiDraftCommand command) {
    // 1) ?꾩옱 ?쒓컖 湲곗??쇰줈 珥덉븞 諛섎젮 update瑜??꾩엫
    return memeEmojiAtomicRepository.rejectDraft(command, Instant.now(clock));
  }

  @Override
  public MemeEmojiPack create(CreateMemeEmojiCommand command) {
    // 1) ?꾩옱 ?쒓컖 湲곗??쇰줈 理쒖쥌???뱀씤 ?湲??꾪솚 update瑜??꾩엫
    return memeEmojiAtomicRepository.create(command, Instant.now(clock));
  }

  @Override
  public MemeEmojiPack approveFinal(ApproveMemeEmojiFinalCommand command) {
    // 1) ?꾩옱 ?쒓컖 湲곗??쇰줈 理쒖쥌???뱀씤 update瑜??꾩엫
    return memeEmojiAtomicRepository.approveFinal(command, Instant.now(clock));
  }

  @Override
  public MemeEmojiPack rejectFinal(RejectMemeEmojiFinalCommand command) {
    // 1) ?꾩옱 ?쒓컖 湲곗??쇰줈 final 諛섎젮 update瑜??꾩엫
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
