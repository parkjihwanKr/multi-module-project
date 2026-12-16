package com.memecommerce.reaction.app;

import com.memecommerce.comment.port.export.service.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.service.CommentQueryOutboundPortV1;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.post.port.export.service.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.service.PostQueryOutboundPortV1;
import com.memecommerce.reaction.app.policy.ReactionPolicies;
import com.memecommerce.reaction.app.support.ReactionEmojiSnapshots;
import com.memecommerce.reaction.app.support.ReactionTargetSnapshots;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.app.ReactionApplicationServiceV1;
import com.memecommerce.reaction.port.app.ReactionCompensateApplicationServiceV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.port.service.ReactionTxnServiceV1;
import com.memecommerce.reaction.port.usecase.command.CreateReactionCommand;
import com.memecommerce.reaction.port.usecase.command.PatchReactionCommand;
import com.memecommerce.reaction.port.usecase.query.GetReactionSummaryPageQuery;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;
import com.memecommerce.reaction.port.usecase.request.PatchReactionRequest;
import com.memecommerce.reaction.port.usecase.response.CreateReactionResponse;
import com.memecommerce.reaction.port.usecase.response.GetReactionSummaryPageResponse;
import com.memecommerce.reaction.port.usecase.response.PatchReactionResponse;
import com.memecommerce.reaction.port.usecase.result.ReactionSummaryResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionApplicationServiceImplV1 implements ReactionApplicationServiceV1 {

  private final ReactionPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PostQueryOutboundPortV1 postQueryOutboundPort;
  private final PostCommandOutboundPortV1 postCommandOutboundPort;
  private final CommentQueryOutboundPortV1 commentQueryOutboundPort;
  private final CommentCommandOutboundPortV1 commentCommandOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final EmojiItemEntitlementQueryOutboundPortV1 entitlementQueryOutboundPort;
  private final ReactionQueryServiceV1 queryService;
  private final ReactionTxnServiceV1 txnService;
  private final ReactionCompensateApplicationServiceV1 compensateApplicationService;

  @Override
  public CreateReactionResponse create(CreateReactionRequest request) {
    // 1) 요청 사용자 식별 정보 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 리액션 대상 게시글/댓글 스냅샷 조회
    ReactionTargetSnapshots targetSnapshots =
        getTargetSnapshots(request.getTargetType(), request.getTargetId());

    // 3) 리액션 이모지 타입에 맞는 스냅샷 조회
    ReactionEmojiSnapshots emojiSnapshots =
        getReactionEmojiSnapshots(request.getEmojiType(), request.getReactionEmojiId());

    // 4) 동일 사용자/대상/이모지 조합의 중복 리액션 여부 확인
    boolean reactionAlreadyExists = queryService.existsByTargetUserEmoji(
        request.getTargetType(),
        request.getTargetId(),
        userIdentitySnapshot.getSub(),
        request.getEmojiType(),
        request.getReactionEmojiId());

    // 5) 리액션 생성 가능 여부 검증
    policies.validateCreate(
        userIdentitySnapshot,
        targetSnapshots.getPostSnapshot(),
        targetSnapshots.getCommentSnapshot(),
        emojiSnapshots.getMemeEmojiSnapshot(),
        emojiSnapshots.getEmojiImageSnapshot(),
        request,
        reactionAlreadyExists);

    if (request.getTargetType() == ReactionTargetType.CATALOG_COMMENT) {
      String packId = request.getEmojiType() == ReactionEmojiType.EMOJI
          ? emojiSnapshots.getEmojiImageSnapshot().getEmojiPackId() : emojiSnapshots.getMemeEmojiSnapshot().getId();
      if (!entitlementQueryOutboundPort.isOwned(
          request.getEntitlementId(), userIdentitySnapshot.getSub(), request.getEmojiType().getCode(), packId)) {
        throw new ReactionCustomException(ReactionExceptionCode.ENTITLEMENT_REQUIRED);
      }
    }

    // 6) 리액션 본문과 유니크 키를 트랜잭션으로 생성
    Reaction reaction = txnService.createUnique(
        CreateReactionCommand.of(
            request.getTargetType(),
            request.getTargetId(),
            request.getEmojiType(),
            request.getReactionEmojiId(),
            userIdentitySnapshot.getSub()));

    // Catalog counts are derived from stored reactions, so there is no second write to compensate.
    if (reaction.getTargetType() == ReactionTargetType.CATALOG_COMMENT) {
      return CreateReactionResponse.from(reaction);
    }

    try {
      // 7) 리액션 대상의 reactionCount 증가
      increaseTargetReactionCount(reaction.getTargetType(), reaction.getTargetId());
    } catch (RuntimeException e) {
      // 8) 카운트 증가 실패 시 생성된 리액션 보상 처리
      compensateApplicationService.compensateCreate(reaction, e);
      throw e;
    }

    // 9) 생성 결과 응답 변환
    return CreateReactionResponse.from(reaction);
  }

  @Override
  public void cancel(CancelReactionRequest request) {
    // 1) 요청 컨텍스트 검증
    if (request == null)
      throw new ReactionCustomException(ReactionExceptionCode.CANCEL_CONTEXT_REQUIRED);

    // 2) 요청 사용자 식별 정보와 취소 대상 리액션 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Reaction reaction = queryService.getById(request.getId());
    if (reaction.getTargetType() == ReactionTargetType.CATALOG_COMMENT) {
      policies.validateCancel(userIdentitySnapshot, reaction, request, null);
      txnService.deleteUnique(reaction);
      return;
    }
    ReactionTargetSnapshots targetSnapshots =
        getTargetSnapshots(reaction.getTargetType(), reaction.getTargetId());

    // 3) 리액션 취소 가능 여부 검증
    policies.validateCancel(
        userIdentitySnapshot, reaction, request, targetSnapshots.getPostSnapshot());

    // 4) 대상 카운트 감소 이후 삭제 실패 시 보상 여부를 판단하기 위한 플래그 준비
    boolean reactionCountDecreased = false;
    try {
      // 5) 리액션 대상의 reactionCount 감소
      decreaseTargetReactionCount(reaction.getTargetType(), reaction.getTargetId());
      reactionCountDecreased = true;

      // 6) 리액션 본문과 유니크 키를 트랜잭션으로 삭제
      txnService.deleteUnique(reaction);
    } catch (RuntimeException e) {
      // 7) 카운트 감소 후 삭제 실패 시 reactionCount 복구 보상 처리
      if (reactionCountDecreased) {
        compensateApplicationService.compensateCancel(reaction, e);
      }
      throw e;
    }
  }

  @Override
  public PageResult<GetReactionSummaryPageResponse> getSummaryPage(
      GetReactionSummaryPageRequest request) {
    // 1) 요청 값 검증
    if (request == null)
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);

    // 2) 리액션 요약 대상 게시글/댓글 스냅샷 조회
    ReactionTargetSnapshots targetSnapshots =
        getTargetSnapshots(request.getTargetType(), request.getTargetId());

    // 3) 리액션 요약 조회 가능 여부 검증
    policies.validateGetSummaryPage(
        targetSnapshots.getPostSnapshot(),
        targetSnapshots.getCommentSnapshot(),
        request);

    // 4) 리액션 요약 페이지 조회
    var reactionPageResult =
        queryService.getSummaryPage(GetReactionSummaryPageQuery.from(request));

    // 5) 이모지 식별자 기준으로 표시용 이름/이미지 정보 보강
    var enrichedEmojiCounts = enrichEmojiCounts(reactionPageResult.getItems());

    // 6) 페이지 응답 변환
    return GetReactionSummaryPageResponse.pageOf(
        enrichedEmojiCounts,
        reactionPageResult.getNextCursor(),
        reactionPageResult.isHasMore());
  }

  @Override
  public PatchReactionResponse patch(PatchReactionRequest request) {
    // 1) 요청 값 검증
    if (request == null)
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);

    // 2) 요청 사용자 식별 정보와 기존 리액션 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Reaction before = queryService.getById(request.getId());
    if (before.getTargetType() == ReactionTargetType.CATALOG_COMMENT
        || request.getTargetType() == ReactionTargetType.CATALOG_COMMENT) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    // 3) 변경 대상 게시글/댓글 스냅샷 조회
    ReactionTargetSnapshots targetSnapshots =
        getTargetSnapshots(request.getTargetType(), request.getTargetId());

    // 4) 변경할 리액션 이모지 타입에 맞는 스냅샷 조회
    ReactionEmojiSnapshots emojiSnapshots =
        getReactionEmojiSnapshots(request.getEmojiType(), request.getReactionEmojiId());

    // 5) 리액션 수정 가능 여부 검증
    policies.validatePatch(
        userIdentitySnapshot,
        before,
        request,
        targetSnapshots.getPostSnapshot(),
        targetSnapshots.getCommentSnapshot(),
        emojiSnapshots.getMemeEmojiSnapshot(),
        emojiSnapshots.getEmojiImageSnapshot());

    // 6) 동일 사용자/대상/이모지 조합의 다른 리액션 존재 여부 확인
    queryService.findByTargetUserEmoji(
            request.getTargetType(),
            request.getTargetId(),
            userIdentitySnapshot.getSub(),
            request.getEmojiType(),
            request.getReactionEmojiId())
        .filter(existing -> !existing.getId().equals(before.getId()))
        .ifPresent(existing -> {
          throw new ReactionCustomException(ReactionExceptionCode.ALREADY_EXISTS);
        });

    // 7) 리액션 본문과 유니크 키를 트랜잭션으로 수정
    Reaction after = txnService.patchUnique(
        before,
        PatchReactionCommand.of(
            request.getTargetType(),
            request.getTargetId(),
            request.getEmojiType(),
            request.getReactionEmojiId(),
            userIdentitySnapshot.getSub()));

    // 8) 수정 결과 응답 변환
    return PatchReactionResponse.from(after);
  }

  private void increaseTargetReactionCount(ReactionTargetType targetType, String targetId) {
    // 1) 게시글 대상이면 게시글 reactionCount 증가
    if (targetType == ReactionTargetType.POST) {
      postCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    // 2) 댓글 대상이면 댓글 reactionCount 증가
    if (targetType == ReactionTargetType.COMMENT) {
      commentCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    // 3) 지원하지 않는 대상 타입이면 예외 처리
    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private void decreaseTargetReactionCount(ReactionTargetType targetType, String targetId) {
    // 1) 게시글 대상이면 게시글 reactionCount 감소
    if (targetType == ReactionTargetType.POST) {
      postCommandOutboundPort.decreaseReactionCount(targetId);
      return;
    }

    // 2) 댓글 대상이면 댓글 reactionCount 감소
    if (targetType == ReactionTargetType.COMMENT) {
      commentCommandOutboundPort.decreaseReactionCount(targetId);
      return;
    }

    // 3) 지원하지 않는 대상 타입이면 예외 처리
    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private ReactionTargetSnapshots getTargetSnapshots(ReactionTargetType targetType, String targetId) {
    if (targetType == ReactionTargetType.CATALOG_COMMENT) {
      return ReactionTargetSnapshots.comment(commentQueryOutboundPort.getSnapshotById(targetId));
    }

    // 1) 게시글 대상이면 게시글 스냅샷 조회
    if (targetType == ReactionTargetType.POST) {
      return ReactionTargetSnapshots.post(postQueryOutboundPort.getSnapshotById(targetId));
    }

    // 2) 댓글 대상이면 댓글 스냅샷 조회
    if (targetType == ReactionTargetType.COMMENT) {
      var commentSnapshot = commentQueryOutboundPort.getSnapshotById(targetId);
      return ReactionTargetSnapshots.comment(
          postQueryOutboundPort.getSnapshotById(commentSnapshot.getPostId()),
          commentSnapshot);
    }

    // 3) 지원하지 않는 대상 타입이면 예외 처리
    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private ReactionEmojiSnapshots getReactionEmojiSnapshots(
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
    // 1) 밈 이모지 타입이면 밈 이모지 스냅샷 조회
    if (emojiType == ReactionEmojiType.MEME_EMOJI) {
      return ReactionEmojiSnapshots.memeEmoji(
          memeEmojiQueryOutboundPort.getSnapshotById(reactionEmojiId));
    }

    // 2) 기본 이모지 타입이면 이모지 이미지 스냅샷 조회
    if (emojiType == ReactionEmojiType.EMOJI) {
      return ReactionEmojiSnapshots.emojiImage(
          emojiQueryOutboundPort.getImageSnapshotById(reactionEmojiId));
    }

    // 3) 지원하지 않는 이모지 타입이면 예외 처리
    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private List<ReactionSummaryResult.EmojiCount> enrichEmojiCounts(
      List<ReactionSummaryResult.EmojiCount> emojiCounts) {
    // 1) 보강할 리액션 요약 목록이 없으면 빈 목록 반환
    if (emojiCounts == null || emojiCounts.isEmpty()) {
      return List.of();
    }

    // 2) 기본 이모지 타입의 이미지 ID 목록 추출
    Set<String> defaultEmojiIds = emojiCounts.stream()
        .filter(emojiCount -> emojiCount != null
            && ReactionEmojiType.EMOJI.getCode().equals(emojiCount.getEmojiType()))
        .map(ReactionSummaryResult.EmojiCount::getReactionEmojiId)
        .filter(id -> id != null && !id.isBlank())
        .collect(Collectors.toCollection(LinkedHashSet::new));

    // 3) 밈 이모지 타입의 ID 목록 추출
    Set<String> memeEmojiIds = emojiCounts.stream()
        .filter(emojiCount -> emojiCount != null
            && ReactionEmojiType.MEME_EMOJI.getCode().equals(emojiCount.getEmojiType()))
        .map(ReactionSummaryResult.EmojiCount::getReactionEmojiId)
        .filter(id -> id != null && !id.isBlank())
        .collect(Collectors.toCollection(LinkedHashSet::new));

    // 4) 밈 이모지와 기본 이모지 이미지 스냅샷 일괄 조회
    Map<String, MemeEmojiPackSnapshot> memeEmojiSnapshots =
        getMemeEmojiSnapshotsById(memeEmojiIds);
    Map<String, EmojiPackImageSnapshot> emojiImageSnapshots =
        getEmojiImageSnapshotsById(defaultEmojiIds);

    // 5) 밈 이모지가 참조하는 이모지팩 ID 목록 추출

    // 6) 밈 이모지 표시 이미지 보강에 필요한 이모지팩 스냅샷 조회

    // 7) 각 리액션 요약에 표시용 이름/이미지 정보 보강
    return emojiCounts.stream()
        .filter(emojiCount -> emojiCount != null)
        .map(emojiCount -> enrichEmojiCount(
            emojiCount,
            memeEmojiSnapshots,
            emojiImageSnapshots))
        .toList();
  }

  private Map<String, MemeEmojiPackSnapshot> getMemeEmojiSnapshotsById(Set<String> memeEmojiIds) {
    // 1) 조회할 밈 이모지 ID가 없으면 빈 Map 반환
    if (memeEmojiIds == null || memeEmojiIds.isEmpty()) {
      return Map.of();
    }

    // 2) 밈 이모지 스냅샷 일괄 조회
    Map<String, MemeEmojiPackSnapshot> snapshots =
        memeEmojiQueryOutboundPort.getSnapshotsByIds(memeEmojiIds);

    // 3) 조회 결과가 null이면 빈 Map으로 정규화
    return snapshots == null ? Map.of() : snapshots;
  }

  private Map<String, EmojiPackImageSnapshot> getEmojiImageSnapshotsById(Set<String> emojiIds) {
    // 1) 조회할 기본 이모지 이미지 ID가 없으면 빈 Map 반환
    if (emojiIds == null || emojiIds.isEmpty()) {
      return Map.of();
    }

    // 2) 기본 이모지 이미지 스냅샷 일괄 조회
    Map<String, EmojiPackImageSnapshot> snapshots =
        emojiQueryOutboundPort.getImageSnapshotsByIds(emojiIds);

    // 3) 조회 결과가 null이면 빈 Map으로 정규화
    return snapshots == null ? Map.of() : snapshots;
  }

    // 1) 조회할 이모지팩 ID가 없으면 빈 Map 반환

    // 2) 이모지팩 스냅샷 일괄 조회

    // 3) 조회 결과가 null이면 빈 Map으로 정규화
  private ReactionSummaryResult.EmojiCount enrichEmojiCount(
      ReactionSummaryResult.EmojiCount emojiCount,
      Map<String, MemeEmojiPackSnapshot> memeEmojiSnapshots,
      Map<String, EmojiPackImageSnapshot> emojiImageSnapshots) {
    // 1) 보강 대상이 없으면 null 반환
    if (emojiCount == null) {
      return null;
    }

    // 2) 기본 이모지 타입이면 이모지 이미지 스냅샷 기준으로 이름/이미지 보강
    if (ReactionEmojiType.EMOJI.getCode().equals(emojiCount.getEmojiType())) {
      EmojiPackImageSnapshot emojiImageSnapshot =
          emojiImageSnapshots.get(emojiCount.getReactionEmojiId());

      return ReactionSummaryResult.EmojiCount.builder()
          .emojiType(emojiCount.getEmojiType())
          .reactionEmojiId(emojiCount.getReactionEmojiId())
          .name(emojiImageSnapshot == null ? null : emojiImageSnapshot.getEmojiPackName())
          .imageKey(emojiImageSnapshot == null ? null : emojiImageSnapshot.getImageKey())
          .count(emojiCount.getCount())
          .myReactionId(emojiCount.getMyReactionId())
          .build();
    }

    // 3) 밈 이모지 타입이면 밈 이모지와 원본 이모지팩 기준으로 이름/이미지 보강
    if (ReactionEmojiType.MEME_EMOJI.getCode().equals(emojiCount.getEmojiType())) {
      MemeEmojiPackSnapshot memeEmojiPackSnapshot =
          memeEmojiSnapshots.get(emojiCount.getReactionEmojiId());

      return ReactionSummaryResult.EmojiCount.builder()
          .emojiType(emojiCount.getEmojiType())
          .reactionEmojiId(emojiCount.getReactionEmojiId())
          .name(memeEmojiPackSnapshot == null ? null : memeEmojiPackSnapshot.getName())
          .imageKey(memeEmojiPackSnapshot == null ? null : memeEmojiPackSnapshot.getPrimaryImageKey())
          .count(emojiCount.getCount())
          .myReactionId(emojiCount.getMyReactionId())
          .build();
    }

    // 4) 지원하지 않는 이모지 타입이면 원본 요약 값을 그대로 반환
    return emojiCount;
  }
}
