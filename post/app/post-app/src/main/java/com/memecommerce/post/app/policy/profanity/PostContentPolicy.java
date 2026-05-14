package com.memecommerce.post.app.policy.profanity;

public interface PostContentPolicy {
  void validate(String title, String content);
  void validateTitle(String title);
  void validateContent(String content);
}
