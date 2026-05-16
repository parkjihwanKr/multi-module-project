package com.memecommerce.comment.domain.factory;

import com.memecommerce.comment.domain.entity.Comment;
import java.time.Instant;
import java.util.UUID;

public class CommentFactory {
  public CommentFactory(){}

  public Comment of(String sub, String postId, String content, Instant now){
    final String commentId = generateId();
    return Comment.Builder.builder()
        .userSub(sub)
        .postId(postId)
        .content(content)
        .replyCount(0)
        .rootCommentId(commentId)
        .id(commentId)
        .ver(1L)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
