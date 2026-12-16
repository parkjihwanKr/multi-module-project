package com.memecommerce.comment.domain.factory;

import com.memecommerce.comment.domain.entity.Comment;
import java.time.Instant;
import java.util.UUID;

public class CommentFactory {
  public CommentFactory(){}

  public Comment of(String sub, String postId, String content, Instant now){
    final String commentId = generateId();
    return Comment.builder()
        .userSub(sub)
        .postId(postId)
        .content(content)
        .replyCount(0)
        .reactionCount(0)
        .rootCommentId(commentId)
        .id(commentId)
        .ver(1L)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public Comment replyOf(
      String sub,
      String postId,
      String parentCommentId,
      String rootCommentId,
      String content,
      Instant now) {
    final String commentId = generateId();
    return Comment.builder()
        .userSub(sub)
        .postId(postId)
        .parentCommentId(parentCommentId)
        .rootCommentId(rootCommentId)
        .content(content)
        .replyCount(0)
        .reactionCount(0)
        .id(commentId)
        .ver(1L)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public Comment catalogOf(String sub, String commerceCatalogId, String content,
      int rating, Instant now) {
    String id = generateId();
    return Comment.builder().id(id).rootCommentId(id).userSub(sub)
        .commerceCatalogId(commerceCatalogId).content(content).rating(rating)
        .moderationStatus("VISIBLE")
        .replyCount(0).reactionCount(0).ver(1L)
        .createdAt(now).updatedAt(now).build();
  }

  public Comment catalogReplyOf(String sub, Comment parent, String content, Instant now) {
    return Comment.builder().id(generateId()).userSub(sub)
        .commerceCatalogId(parent.getCommerceCatalogId())
        .moderationStatus("VISIBLE")
        .parentCommentId(parent.getId()).rootCommentId(parent.getRootCommentId())
        .content(content).replyCount(0).reactionCount(0).ver(1L)
        .createdAt(now).updatedAt(now).build();
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
