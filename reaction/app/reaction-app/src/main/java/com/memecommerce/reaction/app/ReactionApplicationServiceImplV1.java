package com.memecommerce.reaction.app;

import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.CommentQueryOutboundPortV1;
import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.app.policy.ReactionPolicies;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.app.ReactionApplicationServiceV1;
import com.memecommerce.reaction.port.app.ReactionCompensateApplicationServiceV1;
import com.memecommerce.reaction.port.usecase.result.ReactionSummaryResult;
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
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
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
  private final ReactionQueryServiceV1 queryService;
  private final ReactionTxnServiceV1 txnService;
  private final ReactionCompensateApplicationServiceV1 compensateApplicationService;

  @Override
  public CreateReactionResponse create(CreateReactionRequest request) {
    if (request == null)
      throw new ReactionCustomException(ReactionExceptionCode.CREATE_CONTEXT_REQUIRED);

    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    TargetSnapshots targetSnapshots =
        getTargetSnapshots(request.getTargetType(), request.getTargetId());

    MemeEmojiSnapshot memeEmojiSnapshot = null;
    EmojiPackSnapshot emojiPackSnapshot = null;
    if (request.getEmojiType() == ReactionEmojiType.MEME_EMOJI) {
      memeEmojiSnapshot = memeEmojiQueryOutboundPort.getSnapshotById(request.getReactionEmojiId());
    } else if (request.getEmojiType() == ReactionEmojiType.EMOJI) {
      emojiPackSnapshot = emojiQueryOutboundPort.getById(request.getReactionEmojiId());
    } else {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    policies.validateCreate(
        userIdentitySnapshot,
        targetSnapshots.postSnapshot(),
        targetSnapshots.commentSnapshot(),
        memeEmojiSnapshot,
        emojiPackSnapshot,
        request);

    if (queryService.existsByTargetUserEmoji(
        request.getTargetType(),
        request.getTargetId(),
        userIdentitySnapshot.getSub(),
        request.getEmojiType(),
        request.getReactionEmojiId())) {
      throw new ReactionCustomException(ReactionExceptionCode.ALREADY_EXISTS);
    }

    Reaction reaction = txnService.createUnique(
        CreateReactionCommand.of(
            request.getTargetType(),
            request.getTargetId(),
            request.getEmojiType(),
            request.getReactionEmojiId(),
            userIdentitySnapshot.getSub()));

    try {
      increaseTargetReactionCount(reaction.getTargetType(), reaction.getTargetId());
    } catch (RuntimeException e) {
      compensateApplicationService.compensateCreate(reaction, e);
      throw e;
    }

    return CreateReactionResponse.from(reaction);
  }

  @Override
  public void cancel(CancelReactionRequest request) {
    if (request == null)
      throw new ReactionCustomException(ReactionExceptionCode.CANCEL_CONTEXT_REQUIRED);

    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Reaction reaction = queryService.getById(request.getId());

    policies.validateCancel(userIdentitySnapshot, reaction, request);

    boolean reactionCountDecreased = false;
    try {
      decreaseTargetReactionCount(reaction.getTargetType(), reaction.getTargetId());
      reactionCountDecreased = true;
      txnService.deleteUnique(reaction);
    } catch (RuntimeException e) {
      if (reactionCountDecreased) {
        compensateApplicationService.compensateCancel(reaction, e);
      }
      throw e;
    }
  }

  @Override
  public PageResult<GetReactionSummaryPageResponse> getSummaryPage(
      GetReactionSummaryPageRequest request) {
    if (request == null)
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);

    TargetSnapshots targetSnapshots =
        getTargetSnapshots(request.getTargetType(), request.getTargetId());

    policies.validateGetSummaryPage(
        targetSnapshots.postSnapshot(),
        targetSnapshots.commentSnapshot(),
        request);

    var reactionPageResult =
        queryService.getSummaryPage(GetReactionSummaryPageQuery.from(request));
    var enrichedEmojiCounts = enrichEmojiCounts(reactionPageResult.getItems());

    return GetReactionSummaryPageResponse.pageOf(
        enrichedEmojiCounts,
        reactionPageResult.getNextCursor(),
        reactionPageResult.isHasMore());
  }

  @Override
  public PatchReactionResponse patch(PatchReactionRequest request) {
    if (request == null)
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);

    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Reaction before = queryService.getById(request.getId());

    TargetSnapshots targetSnapshots =
        getTargetSnapshots(request.getTargetType(), request.getTargetId());

    MemeEmojiSnapshot memeEmojiSnapshot = null;
    EmojiPackSnapshot emojiPackSnapshot = null;
    if (request.getEmojiType() == ReactionEmojiType.MEME_EMOJI) {
      memeEmojiSnapshot = memeEmojiQueryOutboundPort.getSnapshotById(request.getReactionEmojiId());
    } else if (request.getEmojiType() == ReactionEmojiType.EMOJI) {
      emojiPackSnapshot = emojiQueryOutboundPort.getById(request.getReactionEmojiId());
    } else {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    policies.validatePatch(
        userIdentitySnapshot,
        before,
        request,
        targetSnapshots.postSnapshot(),
        targetSnapshots.commentSnapshot(),
        memeEmojiSnapshot,
        emojiPackSnapshot);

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

    Reaction after = txnService.patchUnique(
        before,
        PatchReactionCommand.of(
            request.getTargetType(),
            request.getTargetId(),
            request.getEmojiType(),
            request.getReactionEmojiId(),
            userIdentitySnapshot.getSub()));

    return PatchReactionResponse.from(after);
  }

  private void increaseTargetReactionCount(ReactionTargetType targetType, String targetId) {
    if (targetType == ReactionTargetType.POST) {
      postCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    if (targetType == ReactionTargetType.COMMENT) {
      commentCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private TargetSnapshots getTargetSnapshots(ReactionTargetType targetType, String targetId) {
    if (targetType == ReactionTargetType.POST)
      return new TargetSnapshots(postQueryOutboundPort.getSnapshotById(targetId), null);

    if (targetType == ReactionTargetType.COMMENT)
      return new TargetSnapshots(null, commentQueryOutboundPort.getSnapshotById(targetId));

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private void decreaseTargetReactionCount(ReactionTargetType targetType, String targetId) {
    if (targetType == ReactionTargetType.POST) {
      postCommandOutboundPort.decreaseReactionCount(targetId);
      return;
    }

    if (targetType == ReactionTargetType.COMMENT) {
      commentCommandOutboundPort.decreaseReactionCount(targetId);
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private List<ReactionSummaryResult.EmojiCount> enrichEmojiCounts(
      List<ReactionSummaryResult.EmojiCount> emojiCounts) {
    if (emojiCounts == null || emojiCounts.isEmpty()) {
      return List.of();
    }

    // 1) DEFAULT/MEME_EMOJI별 summary 대상 id 수집
    Set<String> defaultEmojiIds = emojiCounts.stream()
        .filter(emojiCount -> emojiCount != null
            && ReactionEmojiType.EMOJI.getCode().equals(emojiCount.getEmojiType()))
        .map(ReactionSummaryResult.EmojiCount::getReactionEmojiId)
        .filter(id -> id != null && !id.isBlank())
        .collect(Collectors.toCollection(LinkedHashSet::new));

    Set<String> memeEmojiIds = emojiCounts.stream()
        .filter(emojiCount -> emojiCount != null
            && ReactionEmojiType.MEME_EMOJI.getCode().equals(emojiCount.getEmojiType()))
        .map(ReactionSummaryResult.EmojiCount::getReactionEmojiId)
        .filter(id -> id != null && !id.isBlank())
        .collect(Collectors.toCollection(LinkedHashSet::new));

    // 2) MEME_EMOJI snapshot 일괄 조회
    Map<String, MemeEmojiSnapshot> memeEmojiSnapshots =
        getMemeEmojiSnapshotMap(memeEmojiIds);

    // 3) DEFAULT emoji id와 MEME_EMOJI가 참조하는 emoji id 병합
    Set<String> emojiIds = new LinkedHashSet<>(defaultEmojiIds);
    memeEmojiSnapshots.values().stream()
        .map(MemeEmojiSnapshot::getEmojiId)
        .filter(id -> id != null && !id.isBlank())
        .forEach(emojiIds::add);

    // 4) Emoji snapshot 일괄 조회
    Map<String, EmojiPackSnapshot> emojiSnapshots = getEmojiSnapshotMap(emojiIds);

    // 5) summary 결과에 표시용 이름/이미지 정보를 보강
    return emojiCounts.stream()
        .filter(emojiCount -> emojiCount != null)
        .map(emojiCount -> enrichEmojiCount(emojiCount, memeEmojiSnapshots, emojiSnapshots))
        .toList();
  }

  private Map<String, MemeEmojiSnapshot> getMemeEmojiSnapshotMap(Set<String> memeEmojiIds) {
    // 1) 조회 대상이 없으면 외부 포트 호출 생략
    if (memeEmojiIds == null || memeEmojiIds.isEmpty()) {
      return Map.of();
    }

    // 2) 외부 포트가 null을 반환해도 빈 Map으로 방어
    Map<String, MemeEmojiSnapshot> snapshots =
        memeEmojiQueryOutboundPort.getSnapshotsByIds(memeEmojiIds);

    return snapshots == null ? Map.of() : snapshots;
  }

  private Map<String, EmojiPackSnapshot> getEmojiSnapshotMap(Set<String> emojiIds) {
    // 1) 조회 대상이 없으면 외부 포트 호출 생략
    if (emojiIds == null || emojiIds.isEmpty()) return Map.of();

    // 2) 외부 포트가 null을 반환해도 빈 Map으로 방어
    Map<String, EmojiPackSnapshot> snapshots = emojiQueryOutboundPort.getByIds(emojiIds);

    return snapshots == null ? Map.of() : snapshots;
  }

  private ReactionSummaryResult.EmojiCount enrichEmojiCount(
      ReactionSummaryResult.EmojiCount emojiCount,
      Map<String, MemeEmojiSnapshot> memeEmojiSnapshots,
      Map<String, EmojiPackSnapshot> emojiSnapshots) {
    if (emojiCount == null) return null;

    if (ReactionEmojiType.EMOJI.getCode().equals(emojiCount.getEmojiType())) {
      EmojiPackSnapshot emojiPackSnapshot = emojiSnapshots.get(emojiCount.getReactionEmojiId());

      return ReactionSummaryResult.EmojiCount.builder()
          .emojiType(emojiCount.getEmojiType())
          .reactionEmojiId(emojiCount.getReactionEmojiId())
          .name(emojiPackSnapshot == null ? null : emojiPackSnapshot.getName())
          .imageKey(emojiPackSnapshot == null ? null : emojiPackSnapshot.getPrimaryImageKey())
          .count(emojiCount.getCount())
          .build();
    }

    if (ReactionEmojiType.MEME_EMOJI.getCode().equals(emojiCount.getEmojiType())) {
      MemeEmojiSnapshot memeEmojiSnapshot =
          memeEmojiSnapshots.get(emojiCount.getReactionEmojiId());
      EmojiPackSnapshot emojiPackSnapshot =
          memeEmojiSnapshot == null ? null : emojiSnapshots.get(memeEmojiSnapshot.getEmojiId());

      return ReactionSummaryResult.EmojiCount.builder()
          .emojiType(emojiCount.getEmojiType())
          .reactionEmojiId(emojiCount.getReactionEmojiId())
          .name(memeEmojiSnapshot == null ? null : memeEmojiSnapshot.getName())
          .imageKey(emojiPackSnapshot == null ? null : emojiPackSnapshot.getPrimaryImageKey())
          .count(emojiCount.getCount())
          .build();
    }

    return emojiCount;
  }

  private record TargetSnapshots(PostSnapshot postSnapshot, CommentSnapshot commentSnapshot) {}
}