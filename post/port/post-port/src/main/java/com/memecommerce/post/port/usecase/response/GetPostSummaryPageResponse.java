package com.memecommerce.post.port.usecase.response;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.domain.entity.Post;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetPostSummaryPageResponse {
  private final String id;
  private final String userSub;
  private final String title;
  private final String type;
  private final String status;
  private final String accessLevel;
  private final String representativeImageKey;
  private final int commentCount;
  private final int reactionCount;
  private final List<PostReactionSummaryResponse> reactionSummaries;
  private final boolean pinned;
  private final String fixedUntil;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private GetPostSummaryPageResponse(
      String id,
      String userSub,
      String title,
      String type,
      String status,
      String accessLevel,
      String representativeImageKey,
      int commentCount,
      int reactionCount,
      List<PostReactionSummaryResponse> reactionSummaries,
      boolean pinned,
      Instant fixedUntil,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.title = title;
    this.type = type;
    this.status = status;
    this.accessLevel = accessLevel;
    this.representativeImageKey = representativeImageKey;
    this.commentCount = commentCount;
    this.reactionCount = reactionCount;
    this.reactionSummaries =
        reactionSummaries == null ? List.of() : List.copyOf(reactionSummaries);
    this.pinned = pinned;
    this.fixedUntil = PostResponseSupport.isoInstant(fixedUntil);
    this.createdAt = PostResponseSupport.isoInstant(createdAt);
    this.updatedAt = PostResponseSupport.isoInstant(updatedAt);
  }

  public static PageResult<GetPostSummaryPageResponse> listOf(
      List<Post> posts, String nextCursor, boolean hasMore) {
    List<Post> source = posts == null ? List.of() : posts;
    return PageResult.of(
        source.stream().map(GetPostSummaryPageResponse::from).toList(),
        nextCursor,
        hasMore);
  }

  public static GetPostSummaryPageResponse from(Post post) {
    return from(post, List.of());
  }

  public static GetPostSummaryPageResponse from(
      Post post, List<PostReactionSummaryResponse> reactionSummaries) {
    if (post == null) return null;
    return GetPostSummaryPageResponse.builder()
        .id(post.getId())
        .userSub(post.getUserSub())
        .title(post.getTitle())
        .type(post.getType())
        .status(post.getStatus() == null ? null : post.getStatus().getCode())
        .accessLevel(post.getAccessLevel() == null ? null : post.getAccessLevel().getCode())
        .representativeImageKey(resolveRepresentativeImageKey(post))
        .commentCount(post.getCommentCount())
        .reactionCount(post.getReactionCount())
        .reactionSummaries(reactionSummaries)
        .pinned(post.isPinned())
        .fixedUntil(post.getFixedUntil())
        .createdAt(post.getCreatedAt())
        .updatedAt(post.getUpdatedAt())
        .build();
  }

  private static String resolveRepresentativeImageKey(Post post) {
    if (post.getRepresentativeImageKey() != null && !post.getRepresentativeImageKey().isBlank()) {
      return post.getRepresentativeImageKey();
    }

    List<String> imageKeyList = post.getImageKeyList();
    if (imageKeyList == null || imageKeyList.isEmpty()) {
      return null;
    }
    return imageKeyList.stream()
        .filter(key -> key != null && !key.isBlank())
        .findFirst()
        .orElse(null);
  }
}
