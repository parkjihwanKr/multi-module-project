package com.memecommerce.post.port.usecase.response;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.response.GetCommentResponse;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetPostResponse {
  private final String id;
  private final String userSub;
  private final String title;
  private final String content;
  private final String type;
  private final String status;
  private final String accessLevel;
  private final List<String> imageKeyList;
  private final String representativeImageKey;
  private final int commentCount;
  private final int reactionCount;
  private final List<PostReactionSummaryResponse> reactionSummaries;
  private final boolean pinned;
  private final String fixedUntil;
  private final String createdAt;
  private final String updatedAt;
  private final PageResult<GetCommentResponse> comments;

  @Builder
  private GetPostResponse(
      String id,
      String userSub,
      String title,
      String content,
      String type,
      String status,
      String accessLevel,
      List<String> imageKeyList,
      String representativeImageKey,
      int commentCount,
      int reactionCount,
      List<PostReactionSummaryResponse> reactionSummaries,
      boolean pinned,
      Instant fixedUntil,
      Instant createdAt,
      Instant updatedAt,
      PageResult<GetCommentResponse> comments) {
    this.id = id;
    this.userSub = userSub;
    this.title = title;
    this.content = content;
    this.type = type;
    this.status = status;
    this.accessLevel = accessLevel;
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.representativeImageKey = representativeImageKey;
    this.commentCount = commentCount;
    this.reactionCount = reactionCount;
    this.reactionSummaries =
        reactionSummaries == null ? List.of() : List.copyOf(reactionSummaries);
    this.pinned = pinned;
    this.fixedUntil = PostResponseSupport.isoInstant(fixedUntil);
    this.createdAt = PostResponseSupport.isoInstant(createdAt);
    this.updatedAt = PostResponseSupport.isoInstant(updatedAt);
    this.comments = comments == null ? PageResult.empty() : comments;
  }

  public static GetPostResponse from(Post post) {
    return from(post, PageResult.empty(), List.of());
  }

  public static GetPostResponse from(Post post, PageResult<Comment> comments) {
    return from(post, comments, List.of());
  }

  public static GetPostResponse from(
      Post post,
      PageResult<Comment> comments,
      List<PostReactionSummaryResponse> reactionSummaries) {
    if (post == null) return null;
    return GetPostResponse.builder()
        .id(post.getId())
        .userSub(post.getUserSub())
        .title(post.getTitle())
        .content(post.getContent())
        .type(post.getType())
        .status(post.getStatus() == null ? null : post.getStatus().getCode())
        .accessLevel(post.getAccessLevel() == null ? null : post.getAccessLevel().getCode())
        .imageKeyList(post.getImageKeyList())
        .representativeImageKey(post.getRepresentativeImageKey())
        .commentCount(post.getCommentCount())
        .reactionCount(post.getReactionCount())
        .reactionSummaries(reactionSummaries)
        .pinned(post.isPinned())
        .fixedUntil(post.getFixedUntil())
        .createdAt(post.getCreatedAt())
        .updatedAt(post.getUpdatedAt())
        .comments(toCommentResponsePage(comments))
        .build();
  }

  private static PageResult<GetCommentResponse> toCommentResponsePage(
      PageResult<Comment> comments) {
    if (comments == null) return PageResult.empty();
    return comments.mapItems(GetCommentResponse::from);
  }
}
