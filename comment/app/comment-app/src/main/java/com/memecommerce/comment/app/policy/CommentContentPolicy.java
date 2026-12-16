package com.memecommerce.comment.app.policy;

public interface CommentContentPolicy {
  void validateContent(String content);
  boolean containsProhibitedContent(String content);
}
