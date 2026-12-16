package com.memecommerce.memeemoji.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.memeemoji.DeleteMemeEmojiImageCommand;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.contract.app.PatchMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.contract.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import com.memecommerce.memeemoji.port.usecase.constants.MemeEmojiPackConstants;
import com.memecommerce.memeemoji.port.usecase.result.PatchMemeEmojiPackTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class PatchMemeEmojiApplicationServiceImplV1 implements PatchMemeEmojiApplicationServiceV1 {

  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request) {
    // 1) 요청 사용자의 신원과 수정 대상 엔티티를 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = memeEmojiTargetSnapshot.getMemeEmojiPack();

    // 2) patch 정책 기준으로 소유권과 상태를 검증 - REVIEW_PENDING 상태가 아닐 때, 수정 불가능
    boolean isOwner = userIdentitySnapshot.getSub().equals(before.getOwnerSub());
    MemeEmojiPackStatus status = before.getStatus();
    policies.patch().validateCanPatch(isOwner, status);

    // 3) Commerce Catalog projection 은 delta 가 아니라 수정 후 전체 catalog payload 로 생성
    String catalogPayloadToJson =
        commerceCatalogOutboxOutboundPort.serialize(
            SerializeProductCatalogCommand.withImageKeyList(SerializeProductCatalogCommand.of(
                before.getId(),
                request.getName() == null ? before.getName() : request.getName(),
                request.getDescription() == null ? before.getDescription() : request.getDescription(),
                request.getPrice() == null
                    ? before.getPrice().toPlainString() : request.getPrice().toPlainString(),
                null,
                null,
                userIdentitySnapshot.getSub(),
                userIdentitySnapshot.getNickname(),
                null,
                request.getTags() == null
                    ? before.getTags().stream().map(CatalogTag::getCode).toList()
                    : request.getTags().stream().map(CatalogTag::getCode).toList(),
                request.getSearchable() == null ? before.getSearchable() : request.getSearchable(),
                before.getSearchBoostScore() == null
                    ? MemeEmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE
                    : before.getSearchBoostScore(),
                MemeEmojiPackStatus.REVIEW_PENDING.getCode(),
                UseCaseSupport.isoInstant(before.getCreatedAt()),
                UseCaseSupport.isoInstant(
                    request.getSaleStartAt() == null
                        ? before.getSaleStartAt() : request.getSaleStartAt()),
                UseCaseSupport.isoInstant(
                    request.getSaleEndAt() == null
                        ? before.getSaleEndAt() : request.getSaleEndAt())),
                before.getMemeEmojiImageRefs().stream().map(imageRef -> imageRef.getKey()).toList()));

    String catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();

    // 4) patch command 를 수행해 수정 후 전체 patchable 값과 outbox 를 함께 반영
    PatchMemeEmojiPackTxnResult patchResult = memeEmojiCommandService.patch(
        PatchMemeEmojiTxnCommand.of(
            before.getId(),
            userIdentitySnapshot.getSub(),
            request.getName() == null ? before.getName() : request.getName(),
            request.getDescription() == null ? before.getDescription() : request.getDescription(),
            request.getDetails() == null ? before.getDetails() : request.getDetails(),
            request.getTags() == null ? before.getTags() : request.getTags(),
            request.getPrice() == null ? before.getPrice() : request.getPrice(),
            request.getSaleStartAt() == null ? before.getSaleStartAt() : request.getSaleStartAt(),
            request.getSaleEndAt() == null ? before.getSaleEndAt() : request.getSaleEndAt(),
            request.getSearchable() == null ? before.getSearchable() : request.getSearchable(),
            before.getVer(),
            catalogOutboxId,
            catalogPayloadToJson));

    // 5) 수정 결과를 응답 모델로 변환해 반환
    return PatchMemeEmojiResponse.of(
        patchResult.getId(),
        patchResult.getName(),
        patchResult.getDescription(),
        patchResult.getDetails(),
        patchResult.getTags(),
        patchResult.getPrice(),
        patchResult.getSaleStartAt(),
        patchResult.getSaleEndAt(),
        patchResult.getSearchable(),
        patchResult.getStatus(),
        patchResult.getUpdatedAt());
  }

  @Override
  public PatchMemeEmojiFinalImageResponse patchFinalImage(
      PatchMemeEmojiFinalImageRequest request) {
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot targetSnapshot = getTargetSnapshot(request.getMemeEmojiId());
    MemeEmojiPack before = targetSnapshot.getMemeEmojiPack();

    validateCanPatchFinalImage(identity, before);

    List<MemeEmojiImageRef> patchedImageRefs =
        patchRejectedImageRef(before.getMemeEmojiImageRefs(), request);
    boolean hasRejectedImage = patchedImageRefs.stream()
        .anyMatch(ref -> MemeEmojiImageRefStatus.REJECTED.equals(ref.getStatus()));
    MemeEmojiPackStatus nextStatus = hasRejectedImage
        ? MemeEmojiPackStatus.FINAL_REJECTED
        : MemeEmojiPackStatus.FINAL_SUBMIT;

    MemeEmojiPack patched = memeEmojiCommandService.patchFinalImage(
        PatchMemeEmojiFinalImageCommand.of(
            before.getId(),
            before.getStatus(),
            nextStatus,
            hasRejectedImage ? before.getCommissionRejectReason() : null,
            hasRejectedImage,
            patchedImageRefs));

    return PatchMemeEmojiFinalImageResponse.from(patched);
  }

  private void validateCanPatchFinalImage(UserIdentitySnapshot identity, MemeEmojiPack before) {
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    boolean isEmojiIllustrator = before.getEmojiIllustrator() != null
        && before.getEmojiIllustrator().equals(identity.getNickname());

    if (!isAdmin && !(isIllustrator && isEmojiIllustrator)) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (before.getIsDeleted()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ALREADY_DELETED_ITEM);
    }
    if (!MemeEmojiPackStatus.FINAL_REJECTED.equals(before.getStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS,
          before.getStatus() == null ? null : before.getStatus().getCode());
    }
  }

  private List<MemeEmojiImageRef> patchRejectedImageRef(
      List<MemeEmojiImageRef> imageRefs,
      PatchMemeEmojiFinalImageRequest request) {
    boolean[] patched = {false};
    List<MemeEmojiImageRef> updatedRefs = imageRefs.stream()
        .map(ref -> {
          if (!ref.getFileId().equals(request.getMemeEmojiImageId())) {
            return request.isPrimary() ? ref.withPrimary(false) : ref;
          }
          if (!MemeEmojiImageRefStatus.REJECTED.equals(ref.getStatus())) {
            throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS);
          }
          patched[0] = true;
          return MemeEmojiImageRef.of(
              request.getFileId(),
              request.getBucket(),
              request.getKey(),
              request.getContentType(),
              request.getSize(),
              request.isPrimary(),
              MemeEmojiImageRefStatus.PENDING,
              null,
              ref.getCreatedAt(),
              ref.getUpdatedAt());
        })
        .toList();

    if (!patched[0]) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_IMAGE_FILE);
    }
    return updatedRefs;
  }

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmojiPack memeEmojiPack = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmojiPack.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getSnapshotById(memeEmojiPack.getEmojiId());

    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }

  private List<String> fileKeys(List<FileSnapshot> fileSnapshots) {
    if (fileSnapshots == null || fileSnapshots.isEmpty()) {
      return List.of();
    }
    return fileSnapshots.stream()
        .map(FileSnapshot::getKey)
        .filter(Objects::nonNull)
        .distinct()
        .toList();
  }

  private void cleanupMemeEmojiFilesQuietly(String userSub, List<String> fileKeys) {
    if (fileKeys == null || fileKeys.isEmpty()) {
      return;
    }
    try {
      fileOutboundPort.deleteMemeEmojiFile(DeleteMemeEmojiImageCommand.of(userSub, fileKeys));
    } catch (RuntimeException e) {
      log.warn("deleteMemeEmojiFile failed", e);
    }
  }
}
