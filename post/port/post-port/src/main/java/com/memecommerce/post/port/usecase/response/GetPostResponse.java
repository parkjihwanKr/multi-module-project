package com.memecommerce.post.port.usecase.response;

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
  private final boolean pinned;
  private final String fixedUntil;
  private final String createdAt;
  private final String updatedAt;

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
      boolean pinned,
      Instant fixedUntil,
      Instant createdAt,
      Instant updatedAt) {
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
    this.pinned = pinned;
    this.fixedUntil = PostResponseSupport.isoInstant(fixedUntil);
    this.createdAt = PostResponseSupport.isoInstant(createdAt);
    this.updatedAt = PostResponseSupport.isoInstant(updatedAt);
  }

  public static GetPostResponse from(Post post) {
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
        .pinned(post.isPinned())
        .fixedUntil(post.getFixedUntil())
        .createdAt(post.getCreatedAt())
        .updatedAt(post.getUpdatedAt())
        .build();
  }
}
