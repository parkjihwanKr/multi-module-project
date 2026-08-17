package com.memecommerce.emoji.infra.service;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.domain.factory.EmojiFactory;
import com.memecommerce.emoji.infra.repository.EmojiTxnRepositoryImplV1;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.RefundEmojiCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.result.ApproveEmojiTxnResult;
import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiTxnServiceImplV1 implements EmojiTxnServiceV1 {

  private final Clock clock;
  private final EmojiFactory emojiFactory;
  private final EmojiTxnRepositoryImplV1 emojiTxnRepository;

  @Override
  public EmojiPack create(CreateEmojiPackCommand createEmojiPackCommand) {
    // 1) 이미지 참조 목록 생성
    List<EmojiImageRef> emojiImageRefs = getEmojiImageRefs(createEmojiPackCommand.getEmojiImageRefList());

    // 2) 대표 이미지 보정
    List<EmojiImageRef> normalizedImageRefs = normalizePrimaryImageRefs(emojiImageRefs);

    // 3) 대표 이미지 key 추출
    String primaryImageKey = getPrimaryImageKey(normalizedImageRefs);

    // 4) Emoji 생성
    EmojiPack emojiPack = emojiFactory.of(
        createEmojiPackCommand.getId(),
        createEmojiPackCommand.getName(), createEmojiPackCommand.getDescription(),
        createEmojiPackCommand.getOwnerSub(), createEmojiPackCommand.getOwnerNickname(),
        primaryImageKey, normalizedImageRefs,
        createEmojiPackCommand.isDerivative(),
        createEmojiPackCommand.getTags(),
        createEmojiPackCommand.getPrice(),
        createEmojiPackCommand.getSaleStartAt(),
        createEmojiPackCommand.getSaleEndAt(),
        createEmojiPackCommand.isSearchable(),
        createEmojiPackCommand.getSearchBoostScore(),
        getNow());

    // 5) 저장 및 반환
    emojiTxnRepository.create(
        emojiPack, createEmojiPackCommand.getCommerceCatalogPayloadToJson(), getNow());
    return emojiPack;
  }

  @Override
  public PatchEmojiPackTxnResult patch(PatchEmojiPackTxnCommand patchEmojiPackCommand) {
    return emojiTxnRepository.patch(patchEmojiPackCommand, getNow());
  }

  @Override
  public ApproveEmojiTxnResult approve(ApproveEmojiPackCommand approveEmojiPackCommand) {
    return emojiTxnRepository.approve(approveEmojiPackCommand, getNow());
  }

  @Override
  public void softDelete(SoftDeleteEmojiPackTxnCommand command){
    emojiTxnRepository.softDelete(command, getNow());
  }

  @Override
  public void restore(SoftDeleteEmojiPackTxnCommand command) {
    emojiTxnRepository.restore(command, getNow());
  }

  @Override
  public EmojiImageRef patchImage(PatchEmojiPackImageCommand command) {
    return emojiTxnRepository.patchImage(command, getNow());
  }

  @Override
  public EmojiImageRef replacePrimaryImage(ReplacePrimaryEmojiImageCommand command) {
    return emojiTxnRepository.replacePrimaryImage(command, getNow());
  }

  @Override
  public EmojiPack refund(RefundEmojiCommand command) {
    return emojiTxnRepository.refund(command, getNow());
  }

  private List<EmojiImageRef> getEmojiImageRefs(List<CreateEmojiImageCommand> commands) {
    return commands.stream()
        .map(emojiImage -> emojiFactory.imageRefOf(
            emojiImage.getFileKey(),
            emojiImage.getIsPrimary(),
            emojiImage.getSize(),
            emojiImage.getOriginalFilename(),
            emojiImage.getContentType(),
            emojiImage.getFileId()
        ))
        .toList();
  }

  private List<EmojiImageRef> normalizePrimaryImageRefs(List<EmojiImageRef> imageRefs) {
    // 1) 이모지의 이미지 파일이 없는지 확인
    if (imageRefs == null || imageRefs.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE);

    // 2) primary image 결정
    long primaryCount = imageRefs.stream()
        .filter(imageRef -> Boolean.TRUE.equals(imageRef.isPrimary()))
        .count();
    if (primaryCount > 1)
      throw new EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE);
    if (primaryCount == 1) {
      return imageRefs;
    }

    // 3) 대표 이미지가 설정이 되지 않았다면, 맨 처음 올린 이미지를 대표 이미지로 자동 설정
    // -  이모지 생성의 에러를 최소한 방어
    List<EmojiImageRef> normalized = new ArrayList<>();
    for (int i = 0; i < imageRefs.size(); i++) {
      EmojiImageRef imageRef = imageRefs.get(i);
      boolean flag = false;

      // 3-1) ImageRef의 첫 번째 파일을 '대표 이미지' 지정
      if (i == 0) {
        flag = true;
        normalized.add(emojiFactory.imageRefPrimaryOf(imageRef, flag));
        continue;
      }

      // 3-2) 그 이외는 '대표 이미지'가 아닌 일반 이미지로 처리
      normalized.add(emojiFactory.imageRefPrimaryOf(imageRef, flag));
    }

    // 4) 반환
    return normalized;
  }

  private String getPrimaryImageKey(List<EmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .filter(imageRef -> Boolean.TRUE.equals(imageRef.isPrimary()))
        .map(EmojiImageRef::getFileKey)
        .findFirst()
        .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE));
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
