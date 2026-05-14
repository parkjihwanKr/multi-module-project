package com.memecommerce.post.port.usecase.response;

import com.memecommerce.post.domain.entity.Post;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreatePostResponse {
  private final String id;
  private final String userSub;
  private final String title;
  private final String content;
  private final String type;
  private final String status;
  private final List<String> imageKeyList;
  private final int commentCount;
  private final int reactionCount;
  private final boolean pinned;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private CreatePostResponse(
      String id,
      String userSub,
      String title,
      String content,
      String type,
      String status,
      List<String> imageKeyList,
      int commentCount,
      int reactionCount,
      boolean pinned,
      Instant createdAt,
      Instant updatedAt){
    this.id = id;
    this.userSub = userSub;
    this.title = title;
    this.content = content;
    this.type = type;
    this.status = status;
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.commentCount = commentCount;
    this.reactionCount = reactionCount;
    this.pinned = pinned;
    this.createdAt = toIsoInstantString(createdAt);
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static CreatePostResponse from(Post post){
    if (post == null) return null;
    return CreatePostResponse.builder()
        .id(post.getId())
        .userSub(post.getUserSub())
        .title(post.getTitle())
        .content(post.getContent())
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

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
