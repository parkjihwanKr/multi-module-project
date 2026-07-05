package com.memecommerce.post.app.get;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiImageSummarySnapshot;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.snapshot.MemeEmojiImageSummarySnapshot;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.port.app.GetPostApplicationServiceV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import com.memecommerce.post.port.usecase.request.GetPostRequest;
import com.memecommerce.post.port.usecase.request.GetPostSummaryPageRequest;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetPostSummaryPageResponse;
import com.memecommerce.post.port.usecase.response.GetPublicPostSummaryResponse;
import com.memecommerce.post.port.usecase.response.PostReactionSummaryResponse;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.port.usecase.query.GetPostReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.result.GetPostReactionSummaryResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPostApplicationServiceImplV1 implements GetPostApplicationServiceV1 {

  private final PostQueryServiceV1 queryService;
  private final PostPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final CommentQueryServiceV1 commentQueryService;
  private final ReactionQueryServiceV1 reactionQueryService;

  @Override
  public GetPostResponse get(GetPostRequest request) {
    // 1) 게시글 단건 조회
    Post post = queryService.get(request.getId());

    // 2) 비공개 게시글이면 사용자 역할 기준으로 조회 권한 검증
    if (!PostAccessLevel.PUBLIC.equals(post.getAccessLevel())) {
      UserIdentitySnapshot userIdentitySnapshot =
          userQueryOutboundPort.getIdentitySnapshot(request.getSub());

      policies.validateGet(post.getAccessLevel(), userIdentitySnapshot.getRole());
    }

    // 3) 게시글에 연결된 댓글 페이지 조회
    PageResult<Comment> comments =
        commentQueryService.getPageByPostId(
            GetCommentPageQuery.of(post.getId(), request.getCommentPageRequest()));

    // 4) 게시글 리액션 요약 조회
    // 가장 많이 쓰는 순으로 상위 10개만 처리하고,
    // Client에서 클릭 시 다음 상위 목록을 별도 API로 조회할 수 있다.
    List<GetPostReactionSummaryResult> postReactionSummaryResults =
        reactionQueryService.getTop10PostSummaryList(
            GetPostReactionSummaryListQuery.topUsed(post.getId(), 10));

    // 5) 리액션 요약 결과에 이모지/밈이모지 이미지 정보를 결합
    List<PostReactionSummaryResponse> reactionSummaries =
        getReactionSummaryResponses(postReactionSummaryResults);

    // 6) 게시글, 댓글 페이지, 리액션 요약을 최종 응답으로 변환
    return GetPostResponse.from(post, comments, reactionSummaries);
  }

  @Override
  public List<GetPublicPostSummaryResponse> getSummaryList() {
    // 1) 공개 게시글 목록 조회
    List<Post> posts = queryService.getPublicList();

    // 2) 공개 게시글 요약 응답으로 변환
    return posts.stream()
        .map(GetPublicPostSummaryResponse::from)
        .toList();
  }

  @Override
  public PageResult<GetPostSummaryPageResponse> getSummaryPage(
      GetPostSummaryPageRequest request) {
    // 1) 게시글 요약 페이지 조회 Query 생성 후 조회
    PageResult<Post> postPageResult =
        queryService.getSummarized(GetSummarizedPostPageQuery.from(request));

    // 2) 게시글 페이지 결과를 응답 페이지 형식으로 변환
    return GetPostSummaryPageResponse.listOf(
        postPageResult.getItems(),
        postPageResult.getNextCursor(),
        postPageResult.isHasMore());
  }

  private List<PostReactionSummaryResponse> getReactionSummaryResponses(
      List<GetPostReactionSummaryResult> postReactionSummaryResults) {
    // 1) 리액션 요약 결과가 없으면 빈 응답 반환
    if (postReactionSummaryResults == null || postReactionSummaryResults.isEmpty())
      return List.of();

    // 2) 리액션 타입별 이미지 조회 대상 ID 분리
    Set<String> emojiIds = new LinkedHashSet<>();
    Set<String> memeEmojiIds = new LinkedHashSet<>();

    for (GetPostReactionSummaryResult result : postReactionSummaryResults) {
      // 3) null 결과는 응답 조합 대상에서 제외
      if (result == null) continue;

      // 4) 일반 이모지 리액션이면 Emoji ID 목록에 추가
      if (ReactionEmojiType.EMOJI.getCode().equals(result.getEmojiType())) {
        emojiIds.add(result.getReactionEmojiId());
        continue;
      }

      // 5) 밈이모지 리액션이면 MemeEmoji ID 목록에 추가
      if (ReactionEmojiType.MEME_EMOJI.getCode().equals(result.getEmojiType())) {
        memeEmojiIds.add(result.getReactionEmojiId());
        continue;
      }

      // 6) 지원하지 않는 리액션 타입이면 잘못된 요청으로 처리
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }

    // 7) 일반 이모지 이미지 요약 스냅샷 일괄 조회
    Map<String, EmojiImageSummarySnapshot> emojiSnapshots =
        getEmojiImageSummarySnapshotsById(emojiIds);

    // 8) 밈이모지 이미지 요약 스냅샷 일괄 조회
    Map<String, MemeEmojiImageSummarySnapshot> memeEmojiSnapshots =
        getMemeEmojiImageSummarySnapshotsById(memeEmojiIds);

    // 9) 리액션 요약 결과와 이미지 스냅샷을 결합해 응답으로 변환
    return postReactionSummaryResults.stream()
        .filter(Objects::nonNull)
        .map(result -> toReactionSummaryResponse(result, emojiSnapshots, memeEmojiSnapshots))
        .toList();
  }

  private Map<String, EmojiImageSummarySnapshot> getEmojiImageSummarySnapshotsById(
      Set<String> emojiIds) {
    // 1) 조회할 일반 이모지 ID가 없으면 빈 Map 반환
    if (emojiIds == null || emojiIds.isEmpty()) return Map.of();

    // 2) Emoji BC를 통해 이미지 요약 스냅샷 일괄 조회
    List<EmojiImageSummarySnapshot> snapshots =
        emojiQueryOutboundPort.getImageSummarySnapshotsByIds(emojiIds.stream().toList());

    // 3) 조회 결과가 없으면 빈 Map 반환
    if (snapshots == null || snapshots.isEmpty()) return Map.of();

    // 4) 응답 조합을 위해 ID 기준 Map으로 변환
    return snapshots.stream()
        .filter(snapshot -> snapshot != null && snapshot.getId() != null)
        .collect(Collectors.toMap(
            EmojiImageSummarySnapshot::getId,
            Function.identity(),
            (left, right) -> left));
  }

  private Map<String, MemeEmojiImageSummarySnapshot> getMemeEmojiImageSummarySnapshotsById(
      Set<String> memeEmojiIds) {
    // 1) 조회할 밈이모지 ID가 없으면 빈 Map 반환
    if (memeEmojiIds == null || memeEmojiIds.isEmpty()) return Map.of();

    // 2) MemeEmoji BC를 통해 이미지 요약 스냅샷 일괄 조회
    List<MemeEmojiImageSummarySnapshot> snapshots =
        memeEmojiQueryOutboundPort.getImageSummarySnapshotsByIds(
            memeEmojiIds.stream().toList());

    // 3) 조회 결과가 없으면 빈 Map 반환
    if (snapshots == null || snapshots.isEmpty()) return Map.of();

    // 4) 응답 조합을 위해 ID 기준 Map으로 변환
    return snapshots.stream()
        .filter(snapshot -> snapshot != null && snapshot.getId() != null)
        .collect(Collectors.toMap(
            MemeEmojiImageSummarySnapshot::getId,
            Function.identity(),
            (left, right) -> left));
  }

  private PostReactionSummaryResponse toReactionSummaryResponse(
      GetPostReactionSummaryResult result,
      Map<String, EmojiImageSummarySnapshot> emojiSnapshots,
      Map<String, MemeEmojiImageSummarySnapshot> memeEmojiSnapshots) {
    // 1) 일반 이모지 리액션이면 Emoji 스냅샷 기준으로 응답 생성
    if (ReactionEmojiType.EMOJI.getCode().equals(result.getEmojiType())) {
      EmojiImageSummarySnapshot snapshot = emojiSnapshots.get(result.getReactionEmojiId());

      return PostReactionSummaryResponse.builder()
          .emojiType(result.getEmojiType())
          .reactionEmojiId(result.getReactionEmojiId())
          .name(snapshot == null ? null : snapshot.getName())
          .imageKey(snapshot == null ? null : snapshot.getImageKey())
          .count(result.getCount())
          .build();
    }

    // 2) 밈이모지 리액션이면 MemeEmoji 스냅샷 기준으로 응답 생성
    if (ReactionEmojiType.MEME_EMOJI.getCode().equals(result.getEmojiType())) {
      MemeEmojiImageSummarySnapshot snapshot =
          memeEmojiSnapshots.get(result.getReactionEmojiId());

      return PostReactionSummaryResponse.builder()
          .emojiType(result.getEmojiType())
          .reactionEmojiId(result.getReactionEmojiId())
          .name(snapshot == null ? null : snapshot.getName())
          .imageKey(snapshot == null ? null : snapshot.getImageKey())
          .count(result.getCount())
          .build();
    }

    // 3) 지원하지 않는 리액션 타입이면 잘못된 요청으로 처리
    throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
  }
}