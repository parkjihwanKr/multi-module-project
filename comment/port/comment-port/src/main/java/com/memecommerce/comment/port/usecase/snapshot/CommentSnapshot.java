package com.memecommerce.comment.port.usecase.snapshot;

import com.memecommerce.comment.domain.entity.Comment;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CommentSnapshot {

  private final String id;
  private final String postId;
  private final String content;

  @Builder
  private CommentSnapshot(String id, String postId, String content) {
    this.id = id;
    this.postId = postId;
    this.content = content;
  }

  public static CommentSnapshot from(Comment comment){
    return CommentSnapshot.builder()
        .id(comment.getId())
        .postId(comment.getPostId())
        .content(comment.getContent())
        .build();
  }
}
