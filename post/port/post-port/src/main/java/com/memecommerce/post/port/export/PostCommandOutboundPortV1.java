package com.memecommerce.post.port.export;

public interface PostCommandOutboundPortV1 {
  void increaseCommentCount(String postId);
  void decreaseCommentCount(String postId);
}
