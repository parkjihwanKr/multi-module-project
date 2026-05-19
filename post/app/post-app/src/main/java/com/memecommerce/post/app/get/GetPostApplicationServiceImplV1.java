package com.memecommerce.post.app.get;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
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
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.port.app.ReactionApplicationServiceV1;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;
import com.memecommerce.reaction.port.usecase.response.GetReactionSummaryPageResponse;
import com.memecommerce.reaction.port.usecase.sort.ReactionPageSort;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import com.memecommerce.common.pagination.PageRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPostApplicationServiceImplV1 implements GetPostApplicationServiceV1 {

  private final PostQueryServiceV1 queryService;
  private final CommentQueryServiceV1 commentQueryService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ReactionApplicationServiceV1 reactionApplicationService;

  @Override
  public GetPostResponse get(GetPostRequest request) {
    Post post = queryService.get(request.getId());

    if (!PostAccessLevel.PUBLIC.equals(post.getAccessLevel())) {
      UserIdentitySnapshot userIdentitySnapshot =
          userQueryOutboundPort.getIdentitySnapshot(request.getSub());
      policies.validateGet(post.getAccessLevel(), userIdentitySnapshot.getRole());
    }

    PageResult<Comment> comments =
        commentQueryService.getPageByPostId(
            GetCommentPageQuery.of(post.getId(), request.getCommentPageRequest()));

    return GetPostResponse.from(post, comments, getPostReactionSummaries(post.getId()));
  }

  @Override
  public List<GetPublicPostSummaryResponse> getSummaryList() {
    List<Post> posts = queryService.getPublicList();
    return posts.stream()
        .map(GetPublicPostSummaryResponse::from)
        .toList();
  }

  @Override
  public PageResult<GetPostSummaryPageResponse> getSummaryPage(
      GetPostSummaryPageRequest request) {
    PageResult<Post> postPageResult =
        queryService.getSummarized(GetSummarizedPostPageQuery.from(request));

    return GetPostSummaryPageResponse.listOf(
        postPageResult.getItems(),
        postPageResult.getNextCursor(),
        postPageResult.isHasMore());
  }

  private List<PostReactionSummaryResponse> getPostReactionSummaries(String postId) {
    List<GetReactionSummaryPageResponse> defaultSummaries =
        getReactionSummaryPage(postId, ReactionEmojiType.DEFAULT);
    List<GetReactionSummaryPageResponse> memeEmojiSummaries =
        getReactionSummaryPage(postId, ReactionEmojiType.MEME_EMOJI);

    return java.util.stream.Stream.concat(
            defaultSummaries.stream(), memeEmojiSummaries.stream())
        .map(this::toPostReactionSummary)
        .toList();
  }

  private List<GetReactionSummaryPageResponse> getReactionSummaryPage(
      String postId, ReactionEmojiType emojiType) {
    return reactionApplicationService.getSummaryPage(
            GetReactionSummaryPageRequest.of(
                ReactionTargetType.POST,
                postId,
                emojiType,
                ReactionPageSort.MOST_USED,
                PageRequest.of(100, null)))
        .getItems();
  }

  private PostReactionSummaryResponse toPostReactionSummary(
      GetReactionSummaryPageResponse response) {
    return PostReactionSummaryResponse.builder()
        .emojiType(response.getEmojiType())
        .reactionEmojiId(response.getReactionEmojiId())
        .name(response.getName())
        .imageKey(response.getImageKey())
        .count(response.getCount())
        .build();
  }
}
