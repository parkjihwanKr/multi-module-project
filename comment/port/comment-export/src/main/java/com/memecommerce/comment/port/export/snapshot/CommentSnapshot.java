package com.memecommerce.comment.port.export.snapshot;

import com.memecommerce.comment.domain.entity.Comment;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CommentSnapshot {

  private final String id;
  private final String postId;
  private final String content;
  private final String commerceCatalogId;
  private final String moderationStatus;

  public boolean isVisibleCatalogComment() {
    return commerceCatalogId != null && !commerceCatalogId.isBlank()
        && (moderationStatus == null || "VISIBLE".equals(moderationStatus));
  }

  @Builder
  private CommentSnapshot(String id, String postId, String content,
      String commerceCatalogId, String moderationStatus) {
    this.id = id;
    this.postId = postId;
    this.content = content;
    this.commerceCatalogId = commerceCatalogId;
    this.moderationStatus = moderationStatus;
  }

  public static CommentSnapshot from(Comment comment){
    return CommentSnapshot.builder()
        .id(comment.getId())
        .postId(comment.getPostId())
        .content(comment.getContent())
        .commerceCatalogId(comment.getCommerceCatalogId())
        .moderationStatus(comment.getModerationStatus())
        .build();
  }
}
