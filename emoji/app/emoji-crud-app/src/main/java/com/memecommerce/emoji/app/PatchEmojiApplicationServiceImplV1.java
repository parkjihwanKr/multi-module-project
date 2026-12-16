package com.memecommerce.emoji.app;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.emoji.app.payload.EmojiCatalogPayload;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.app.support.ApproveEmojiPackNotificationSender;
import com.memecommerce.emoji.app.support.EmojiFileCleanupSupport;
import com.memecommerce.emoji.app.support.EmojiFileCommandSupport;
import com.memecommerce.emoji.app.support.PatchEmojiImageCommandSupport;
import com.memecommerce.emoji.app.support.PatchEmojiImagePlan;
import com.memecommerce.emoji.app.support.PatchEmojiImagePlanBuilder;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.app.PatchEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCrudPackReaderV1;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.constants.EmojiPackConstants;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emoji.port.usecase.response.ReplacePrimaryEmojiImageResponse;
import com.memecommerce.emoji.port.usecase.result.ApproveEmojiTxnResult;
import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class PatchEmojiApplicationServiceImplV1 implements PatchEmojiApplicationServiceV1 {
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;
  private final Clock clock;

  private final EmojiPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final EmojiCrudPackReaderV1 queryService;
  private final EmojiTxnServiceV1 emojiCommandService;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public PatchEmojiResponse patch(PatchEmojiPackRequest request) {
    // 1) 수정 대상 조회
    EmojiPack before = queryService.getById(request.getEmojiPackId());

    // 2) 요청자 파일 식별 정보 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 3) 권한과 요청 정책 검증
    policies.validatePatch(request, userFileIdentitySnapshot, before);

    // 4) 이미지 변경 계획 생성
    PatchEmojiImagePlan patchEmojiImagePlan =
        PatchEmojiImagePlanBuilder.build(
            fileOutboundPort, before, userFileIdentitySnapshot, request.getEmojiImageRequests());

    // 5) nullable patch 요청을 기존 값과 병합
    String patchedName = request.getName() == null ? before.getName() : request.getName();
    String patchedDescription =
        request.getDescription() == null ? before.getDescription() : request.getDescription();
    boolean patchedDerivative =
        request.hasDerivativeChange() ? request.isDerivative() : before.isDerivative();
    List<CatalogTag> patchedTags =
        request.hasTagChanges() ? request.getTags() : before.getTags();
    BigDecimal patchedPrice =
        request.hasPriceChange() ? request.getPrice() : before.getPrice();
    Instant patchedSaleStartAt =
        request.hasSaleStartAtChange() ? request.getSaleStartAt() : before.getSaleStartAt();
    Instant patchedSaleEndAt =
        request.hasSaleEndAtChange() ? request.getSaleEndAt() : before.getSaleEndAt();
    boolean patchedSearchable =
        request.hasSearchableChange() ? request.isSearchable() : before.isSearchable();
    String patchedPrimaryImageKey =
        resolvePrimaryImageKeyFromCommands(patchEmojiImagePlan.getEmojiImageCommands());

    String catalogPayloadToJson = serializeCatalogPayload(
        before,
        patchedName,
        patchedDescription,
        patchedPrice,
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getNickname(),
        patchedPrimaryImageKey,
        patchedTags,
        patchedSearchable,
        EmojiPackStatus.REVIEW_PENDING,
        patchedSaleStartAt,
        patchedSaleEndAt);

    PatchEmojiPackTxnCommand patchEmojiPackCommand = PatchEmojiPackTxnCommand.of(
        request.getEmojiPackId(),
        request.getSub(),
        patchedName,
        patchedDescription,
        patchedDerivative,
        patchEmojiImagePlan.getEmojiImageCommands(),
        patchedTags,
        patchedPrice,
        patchedSaleStartAt,
        patchedSaleEndAt,
        patchedSearchable,
        EmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE,
        before.getVer(),
        catalogPayloadToJson);

    PatchEmojiPackTxnResult patchResult;
    try {
      // 6) EmojiPack과 Commerce Catalog Outbox를 트랜잭션으로 수정
      patchResult = emojiCommandService.patch(patchEmojiPackCommand);
    } catch (RuntimeException e) {
      // 7) 수정 실패 시 새로 만든 파일 정리
      EmojiFileCleanupSupport.cleanupQuietly(
          fileOutboundPort, userFileIdentitySnapshot.getSub(),
          patchEmojiImagePlan.getNewFileKeys(), log);
      throw e;
    }

    // 8) 수정 성공 후 더 이상 사용하지 않는 기존 파일 정리
    EmojiFileCleanupSupport.cleanupQuietly(
        fileOutboundPort, userFileIdentitySnapshot.getSub(),
        patchEmojiImagePlan.getOldFileKeys(), log);

    // 9) 수정 결과 응답 반환
    return PatchEmojiResponse.from(patchResult);
  }

  @Override
  public ApproveEmojiPackResponse approve(ApproveEmojiPackRequest request) {
    // 1) 승인 요청 사용자 식별 정보 조회
    UserIdentitySnapshot identitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 승인 대상 이모지 팩 조회
    EmojiPack before = queryService.getById(request.getId());

    // 3) 이모지 팩 승인 권한 및 승인 요청 값 검증
    policies.validateApprove(request, identitySnapshot, before);

    // 4) 승인 요청을 Command로 변환 후 이모지 팩 승인 처리
    List<EmojiImageRef> reviewedImageRefs =
        applyApproveDecisions(before.getEmojiImageRefs(), request.getImageDecisions());
    EmojiPackStatus nextStatus = resolveApproveStatus(
        reviewedImageRefs, before.getSaleStartAt(), before.getSaleEndAt(), Instant.now(clock));
    String catalogPayloadToJson = serializeCatalogPayload(
            before,
            before.getName(),
            before.getDescription(),
            before.getPrice(),
            before.getOwnerSub(),
            userQueryOutboundPort
                .getUserFileIdentitySnapshot(before.getOwnerSub())
                .getNickname(),
            resolvePrimaryImageKeyFromImageRefs(reviewedImageRefs),
            before.getTags(),
            before.isSearchable(),
            nextStatus,
            before.getSaleStartAt(),
            before.getSaleEndAt());

    ApproveEmojiTxnResult after =
        emojiCommandService.approve(ApproveEmojiPackCommand.from(
            request,
            before,
            reviewedImageRefs,
            nextStatus,
            catalogPayloadToJson));

    // 5) 승인 결과 알림 전송
    ApproveEmojiPackNotificationSender.sendQuietly(
        notificationCommandOutboundPort, userQueryOutboundPort, after, log);

    // 6) 승인된 이모지 팩 응답 반환
    return ApproveEmojiPackResponse.from(after);
  }

  @Override
  public PatchEmojiImageResponse patchImage(PatchEmojiImageFileRequest request) {
    // 1) 이미지 수정 대상 이모지 팩 조회
    EmojiPack before = queryService.getById(request.getEmojiId());

    // 2) 요청 사용자 파일 식별 정보 조회
    UserFileIdentitySnapshot userFileIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 3) 이미지 수정 권한 및 요청 값 검증
    policies.validatePatchImage(request, userFileIdentitySnapshot, before);

    // 4) 수정 대상 이미지 참조 조회
    EmojiImageRef targetImageRef =
        PatchEmojiImageCommandSupport.findTargetImageRef(before, request.getImageId());

    // 5) 교체할 신규 이미지 파일 생성
    List<FileSnapshot> newFileSnapshots
        = fileOutboundPort.createEmojiImageFiles(
            EmojiFileCommandSupport.toCreateEmojiFileCommandForPatchImage(
                userFileIdentitySnapshot, request));

    // 6) 생성된 파일 결과 검증
    policies.validatePatchImageCreatedFileSnapshots(newFileSnapshots);

    // 7) 단일 이미지 수정 요청 결과로 사용할 신규 파일 스냅샷 추출
    FileSnapshot newFileSnapshot = newFileSnapshots.get(0);
    List<PatchEmojiImageCommand> imageCommands =
        PatchEmojiImageCommandSupport.toPatchEmojiImageCommandsForPatchImage(
            before, request, newFileSnapshot, targetImageRef);
    String catalogPayloadToJson = serializeCatalogPayload(
        before,
        before.getName(),
        before.getDescription(),
        before.getPrice(),
        userFileIdentitySnapshot.getSub(),
        userFileIdentitySnapshot.getNickname(),
        resolvePrimaryImageKeyFromCommands(imageCommands),
        before.getTags(),
        before.isSearchable(),
        EmojiPackStatus.REVIEW_PENDING,
        before.getSaleStartAt(),
        before.getSaleEndAt());

    // 8) 기존 이미지 참조와 신규 파일 정보를 기반으로 이미지 수정 Command 생성
    PatchEmojiPackImageCommand patchEmojiPackImageCommand = PatchEmojiPackImageCommand.of(
        request.getEmojiId(),
        request.getSub(),
        before.getName(),
        before.getDescription(),
        request.getImageId(),
        imageCommands,
        before.getVer(),
        catalogPayloadToJson);

    EmojiImageRef patchedEmojiImageRef;
    try {
      // 9) 이모지 이미지 수정 처리
      patchedEmojiImageRef = emojiCommandService.patchImage(patchEmojiPackImageCommand);
    } catch (RuntimeException re) {
      // 10) 수정 실패 시 새로 생성된 이미지 파일 정리
      EmojiFileCleanupSupport.cleanupQuietly(
          fileOutboundPort, userFileIdentitySnapshot.getSub(),
          List.of(newFileSnapshot.getKey()), log);
      throw re;
    }

    // 11) 수정 성공 후 더 이상 사용하지 않는 기존 이미지 파일 정리
    EmojiFileCleanupSupport.cleanupQuietly(
        fileOutboundPort, userFileIdentitySnapshot.getSub(),
        List.of(targetImageRef.getFileKey()), log);

    // 12) 수정된 이미지 응답 반환
    return PatchEmojiImageResponse.from(patchedEmojiImageRef);
  }

  @Override
  public ReplacePrimaryEmojiImageResponse replacePrimaryImage(
      ReplacePrimaryEmojiImageRequest request) {
    // 1) 대표 이미지 변경 대상 이모지 팩 조회
    EmojiPack before = queryService.getById(request.getEmojiPackId());

    // 2) 대표 이미지 변경 권한 및 요청 값 검증
    policies.validateReplacePrimaryImage(request, before);

    EmojiImageRef targetImageRef =
        PatchEmojiImageCommandSupport.findTargetImageRef(before, request.getEmojiImageId());

    // 4) 이미 대표 이미지인 경우 추가 수정 없이 현재 상태 반환
    if (Boolean.TRUE.equals(targetImageRef.isPrimary())) {
      return ReplacePrimaryEmojiImageResponse.from(before.getId(), targetImageRef);
    }

    // 5) 기존 대표 이미지 해제 및 신규 대표 이미지 지정 Command 목록 생성
    List<PatchEmojiImageCommand> imageCommands =
        PatchEmojiImageCommandSupport.toReplacePrimaryImageCommands(
            before, request.getEmojiImageId());

    // 6) 파일 검증 및 CommerceCatalog Serialize
    UserFileIdentitySnapshot ownerIdentitySnapshot =
        userQueryOutboundPort.getUserFileIdentitySnapshot(before.getOwnerSub());
    String catalogPayloadToJson = serializeCatalogPayload(
        before,
        before.getName(),
        before.getDescription(),
        before.getPrice(),
        before.getOwnerSub(),
        ownerIdentitySnapshot.getNickname(),
        resolvePrimaryImageKeyFromCommands(imageCommands),
        before.getTags(),
        before.isSearchable(),
        before.getStatus(),
        before.getSaleStartAt(),
        before.getSaleEndAt());

    // 7) 대표 이미지 변경 처리
    EmojiImageRef primaryImageRef = emojiCommandService.replacePrimaryImage(
        ReplacePrimaryEmojiImageCommand.of(
            before.getId(),
            request.getSub(),
            request.getEmojiImageId(),
            imageCommands,
            before.getVer(),
            catalogPayloadToJson));

    // 8) 변경된 대표 이미지 응답 반환
    return ReplacePrimaryEmojiImageResponse.from(before.getId(), primaryImageRef);
  }

  private String resolvePrimaryImageKeyFromCommands(List<PatchEmojiImageCommand> imageCommands) {
    return imageCommands.stream()
        .filter(command -> Boolean.TRUE.equals(command.getIsPrimary()))
        .map(PatchEmojiImageCommand::getFileKey)
        .findFirst()
        .orElse(null);
  }

  private String resolvePrimaryImageKeyFromImageRefs(List<EmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .filter(imageRef -> Boolean.TRUE.equals(imageRef.isPrimary()))
        .map(EmojiImageRef::getFileKey)
        .findFirst()
        .orElse(null);
  }

  private String serializeCatalogPayload(
      EmojiPack before,
      String name,
      String description,
      BigDecimal price,
      String ownerSub,
      String ownerNickname,
      String primaryImageKey,
      List<CatalogTag> tags,
      boolean searchable,
      EmojiPackStatus status,
      Instant saleStartAt,
      Instant saleEndAt
  ) {
    return EmojiCatalogPayload.of(
            before.getId(),
            name,
            description,
            price,
            null,
            false,
            ownerSub,
            ownerNickname,
            primaryImageKey,
            before.getEmojiImageRefs().stream().map(EmojiImageRef::getFileKey).toList(),
            tags,
            searchable,
            EmojiPackConstants.DEFAULT_SEARCH_BOOST_SCORE,
            status,
            before.getCreatedAt(),
            saleStartAt,
            saleEndAt)
        .toJson(commerceCatalogOutboxOutboundPort);
  }

  private List<EmojiImageRef> applyApproveDecisions(
      List<EmojiImageRef> imageRefs,
      List<ApproveEmojiPackImageDecision> decisions
  ) {
    Map<String, ApproveEmojiPackImageDecision> decisionByIdentifier =
        decisions.stream()
            .collect(Collectors.toMap(
                ApproveEmojiPackImageDecision::getId,
                Function.identity()));
    return imageRefs.stream()
        .map(imageRef -> applyApproveDecision(
            imageRef,
            decisionByIdentifier.getOrDefault(
                imageRef.getId(),
                decisionByIdentifier.get(imageRef.getFileKey()))))
        .toList();
  }

  private EmojiImageRef applyApproveDecision(
      EmojiImageRef imageRef,
      ApproveEmojiPackImageDecision decision
  ) {
    if (decision.isApprove()) {
      return imageRef.toBuilder()
          .status(EmojiImageStatus.APPROVED)
          .rejectReason(null)
          .build();
    }
    return imageRef.toBuilder()
        .status(EmojiImageStatus.REJECTED)
        .rejectReason(decision.getRejectReason())
        .build();
  }

  static EmojiPackStatus resolveApproveStatus(
      List<EmojiImageRef> imageRefs,
      Instant saleStartAt,
      Instant saleEndAt,
      Instant now) {
    boolean hasRejected = imageRefs.stream()
        .anyMatch(imageRef -> EmojiImageStatus.REJECTED.equals(imageRef.getStatus()));
    if (hasRejected) {
      return EmojiPackStatus.REJECTED;
    }

    return !saleStartAt.isAfter(now) && saleEndAt.isAfter(now)
        ? EmojiPackStatus.ON_SALE
        : EmojiPackStatus.COMING_SOON;
  }
}
