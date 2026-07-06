package com.memecommerce.comment.port.export.service;

public interface CommentCommandOutboundPortV1 {
  void increaseReactionCount(String id);
  void decreaseReactionCount(String id);
}
