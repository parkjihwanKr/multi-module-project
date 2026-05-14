package com.memecommerce.post.port.usecase.response;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedPostResponse {
  private final String id;
  private final String userSub;
  private final String title;
  private final String type;
  private final String status;
  private final List<String> imageKeyList;
  private final int commentCount;
  private final int reactionCount;
  private final boolean pinned;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private GetSummarizedPostResponse(
      String id,
      String userSub,
      String title,
      String type,
      String status,
      List<String> imageKeyList,
      int commentCount,
      int reactionCount,
      boolean pinned,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.title = title;
    this.type = type;
    this.status = status;
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.commentCount = commentCount;
    this.reactionCount = reactionCount;
    this.pinned = pinned;
    this.createdAt = PostResponseSupport.isoInstant(createdAt);
    this.updatedAt = PostResponseSupport.isoInstant(updatedAt);
  }

  public static PageResult<GetSummarizedPostResponse> listOf(
      List<Post> posts, String nextCursor, boolean hasMore) {
    List<Post> source = posts == null ? List.of() : posts;
    return PageResult.of(
        source.stream().map(GetSummarizedPostResponse::from).toList(),
        nextCursor,
        hasMore);
  }

  public static GetSummarizedPostResponse from(Post post) {
    if (post == null) return null;
    return GetSummarizedPostResponse.builder()
        .id(post.getId())
        .userSub(post.getUserSub())
        .title(post.getTitle())
        .type(post.getType())
        .status(post.getStatus())
        .imageKeyList(post.getImageKeyList())
        .commentCount(post.getCommentCount())
        .reactionCount(post.getReactionCount())
        .pinned(post.isPinned())
        .createdAt(post.getCreatedAt())
        .updatedAt(post.getUpdatedAt())
        .build();
  }
}
