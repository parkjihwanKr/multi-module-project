package com.memecommerce.comment.port.export;

public interface CommentCommandOutboundPortV1 {
  void increaseReactionCount(String id);
  void decreaseReactionCount(String id);
}
