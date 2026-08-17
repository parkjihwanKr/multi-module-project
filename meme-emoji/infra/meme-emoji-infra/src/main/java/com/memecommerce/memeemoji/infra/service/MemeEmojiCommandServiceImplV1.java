package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.port.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.port.repository.MemeEmojiTxnRepositoryV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.RefundMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.PatchMemeEmojiPackTxnResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiCommandServiceImplV1 implements MemeEmojiCommandServiceV1 {
  private final Clock clock;
  private final MemeEmojiFactory memeEmojiFactory;
  private final MemeEmojiAtomicRepositoryV1 memeEmojiAtomicRepository;
  private final MemeEmojiTxnRepositoryV1 memeEmojiTxnRepository;

  @Override
  public MemeEmojiPack createDraft(CreateMemeEmojiDraftCommand command) {
    MemeEmojiPack memeEmojiPack = memeEmojiFactory.of(
        command.getOwnerSub(),
        command.getMemeEmojiPackId(),
        command.getMemeId(),
        command.getEmojiId(),
        command.getEmojiIllustrator(),
        command.getName(),
        command.getDescription(),
        command.getDetails(),
        command.getPrice(),
        command.getMemeEmojiImageRefs(),
        command.getTags(),
        command.getSearchable(),
        command.getSearchBoostScore(),
        command.getSaleStartAt(),
        command.getSaleEndAt(),
        command.getNow());

    memeEmojiTxnRepository.createDraft(
        memeEmojiPack, command.getCatalogOutboxId(), command.getCatalogPayloadToJson());

    return memeEmojiPack;
  }

  @Override
  public PatchMemeEmojiPackTxnResult patch(PatchMemeEmojiTxnCommand command) {
    return memeEmojiTxnRepository.patch(command, getNow());
  }

  @Override
  public MemeEmojiPack patchFinalImage(PatchMemeEmojiFinalImageCommand command) {
    return memeEmojiAtomicRepository.patchFinalImage(command, getNow());
  }

  @Override
  public MemeEmojiPack approveDraft(ApproveMemeEmojiDraftCommand command) {
    return memeEmojiAtomicRepository.approveDraft(command, getNow());
  }
  @Override
  public MemeEmojiPack submitFinals(CreateMemeEmojiCommand command) {
    return memeEmojiAtomicRepository.submitFinals(command, getNow());
  }

  @Override
  public MemeEmojiPack approveFinal(ApproveMemeEmojiFinalCommand command) {
    return memeEmojiAtomicRepository.approveFinal(command, getNow());
  }

  @Override
  public MemeEmojiPack rejectFinal(RejectMemeEmojiFinalCommand command) {
    return memeEmojiAtomicRepository.rejectFinal(command, getNow());
  }

  @Override
  public void softDelete(DeleteMemeEmojiCommand command){
    memeEmojiAtomicRepository.softDelete(command, getNow());
  }

  @Override
  public void restore(DeleteMemeEmojiCommand command) {
    memeEmojiAtomicRepository.restore(command, getNow());
  }

  @Override
  public MemeEmojiPack refund(RefundMemeEmojiCommand command) {
    return memeEmojiAtomicRepository.refund(command, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
