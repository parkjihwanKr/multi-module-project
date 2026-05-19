package com.memecommerce.post.app.get;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiImageSummarySnapshot;
import com.memecommerce.memeemoji.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiImageSummarySnapshot;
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
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.port.usecase.query.GetPostReactionSummaryListQuery;
import com.memecommerce.reaction.port.usecase.response.GetTargetEmojiImageResponse;
import com.memecommerce.reaction.port.usecase.result.GetPostReactionSummaryResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPostApplicationServiceImplV1 implements GetPostApplicationServiceV1 {

  private final PostQueryServiceV1 queryService;
  private final CommentQueryServiceV1 commentQueryService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ReactionQueryServiceV1 reactionQueryService;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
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

    // 가장 많이 쓰는 순으로 상위 10개만 처리, Client에서 클릭 시, 그 다음 상위 10개씩 출력 가능
    List<GetPostReactionSummaryResult> postReactionSummaryResults
        = reactionQueryService.getTop10PostSummaryList(
        GetPostReactionSummaryListQuery.topUsed(post.getId(),10));

    List<GetTargetEmojiImageResponse> targetEmojiImageResponse
        = getTargetEmojiImageResponse(postReactionSummaryResults);
    // List<GetPostReactionSummaryResponse> postReactionSummaryResponses
    //     = GetPostReactionSummaryResponse.listOf(postReactionSummaryResults);
    // postReactionSummaryResults
    // return GetPostResponse.from(post, comments);
    return null;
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

  private List<GetTargetEmojiImageResponse> getTargetEmojiImageResponse
      (List<GetPostReactionSummaryResult> postReactionSummaryResults){
    List<String> emojiIdList = new ArrayList<>();
    List<String> memeEmojiIdList = new ArrayList<>();
    for (GetPostReactionSummaryResult getPostReactionSummaryResult : postReactionSummaryResults) {
      if (getPostReactionSummaryResult.getEmojiType().equals("EMOJI"))
        emojiIdList.add(getPostReactionSummaryResult.getReactionEmojiId());
      else if(getPostReactionSummaryResult.getEmojiType().equals("MEME-EMOJI")){
        memeEmojiIdList.add(getPostReactionSummaryResult.getReactionEmojiId());
      }else {
        throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
      }
    }
    List<EmojiImageSummarySnapshot> emojiImageSummarySnapshots
        = emojiQueryOutboundPort.getImageSummarySnapshotsByIds(emojiIdList);
    List<MemeEmojiImageSummarySnapshot> getMemeEmojiImageSummaryResponses
        = memeEmojiQueryOutboundPort.getImageSummarySnapshotsByIds(memeEmojiIdList);
    return null;
  }
}
