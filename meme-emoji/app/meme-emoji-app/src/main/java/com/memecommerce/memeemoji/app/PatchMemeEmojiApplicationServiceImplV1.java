package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiImageRefAssembler;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.port.app.PatchMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.port.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiFinalImageResponse;
import com.memecommerce.memeemoji.port.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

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

  @Override
  public PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request) {
    // 1) 요청 사용자의 신원과 수정 대상 엔티티를 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = memeEmojiTargetSnapshot.getMemeEmojiPack();

    // 2) patch 정책 기준으로 소유권과 상태를 검증
    boolean isOwner = userIdentitySnapshot.getSub().equals(before.getOwnerSub());
    boolean isDeleted = before.getIsDeleted();
    MemeEmojiPackStatus status = before.getStatus();
    policies.patch().validateCanPatch(isOwner, isDeleted, status);

    // 3) 기존 meme-emoji 이미지 파일을 요청 기준으로 교체
    List<FileSnapshot> fileSnapshots = fileOutboundPort.replaceMemeEmojiFile(
        PatchMemeEmojiImageCommand.of(
            userIdentitySnapshot.getSub(),
            request.getId(),
            request.getImageRequests().stream()
                .map(imageRequest -> PatchMemeEmojiImageCommand.FileItem.of(
                    imageRequest.getSize(),
                    imageRequest.getMimeType(),
                    imageRequest.getFileKey(),
                    imageRequest.getOriginalFilename(),
                    imageRequest.getIsPrimary()))
                .toList()));

    // 4) patch command 를 수행해 수정 내용과 상태를 반영
    MemeEmojiPack patched = memeEmojiCommandService.patch(
        PatchMemeEmojiCommand.of(
            request.getId(),
            userIdentitySnapshot.getSub(),
            request.getName(),
            request.getDescription(),
            request.getDetails(),
            MemeEmojiImageRefAssembler.from(fileSnapshots, request.getImageRequests())));

    // 5) 수정 결과를 응답 모델로 변환해 반환
    return PatchMemeEmojiResponse.from(patched);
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
        : MemeEmojiPackStatus.FINAL_PENDING;

    MemeEmojiPack patched = memeEmojiCommandService.patchFinalImage(
        PatchMemeEmojiFinalImageCommand.of(
            before.getId(),
            before.getStatus(),
            nextStatus,
            hasRejectedImage ? before.getReason() : null,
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
}
