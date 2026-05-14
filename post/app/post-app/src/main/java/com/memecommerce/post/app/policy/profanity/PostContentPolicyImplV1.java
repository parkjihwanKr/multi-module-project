package com.memecommerce.post.app.policy.profanity;

import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostContentPolicyImplV1 implements PostContentPolicy {
  private final ProfanityFilter profanityFilter;

  @Override
  public void validate(String title, String content) {
    validateTitle(title);
    validateContent(content);
  }

  @Override
  public void validateTitle(String title) {
    validateField(title, "게시글 제목");
  }

  @Override
  public void validateContent(String content) {
    validateField(content, "게시글 내용");
  }

  private void validateField(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      return;
    }
    if (profanityFilter.contains(value)) {
      throw new PostCustomException(
          PostExceptionCode.INVALID_ARGUMENT,
          fieldName + "에 비속어 또는 금지어가 포함되어 있습니다.");
    }
  }
}
