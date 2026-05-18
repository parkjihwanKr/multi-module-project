package com.memecommerce.post.port.export;

public interface PostCommandOutboundPortV1 {
  void increaseCommentCount(String postId);
  void decreaseCommentCount(String postId);
  void increaseReactionCount(String postId);
  void decreaseReactionCount(String postId);
}
