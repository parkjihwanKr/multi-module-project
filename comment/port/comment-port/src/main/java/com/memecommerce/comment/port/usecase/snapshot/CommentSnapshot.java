package com.memecommerce.comment.port.usecase.snapshot;

import com.memecommerce.comment.domain.entity.Comment;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CommentSnapshot {

  private final String id;
  private final String content;

  @Builder
  private CommentSnapshot(String id, String content) {
    this.id = id;
    this.content = content;
  }

  public static CommentSnapshot from(Comment comment){
    return CommentSnapshot.builder()
        .id(comment.getId())
        .content(comment.getContent())
        .build();
  }
}
