package com.memecommerce.comment.app.policy.profanity;

import com.memecommerce.comment.app.policy.CommentContentPolicy;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.common.utils.ProfanityFilter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentContentPolicyImplV1 implements CommentContentPolicy {
  private final ProfanityFilter profanityFilter;
  @Override
  public void validateContent(String content) {
    validateField(content, "댓글 내용");
  }

  @Override
  public boolean containsProhibitedContent(String content) {
    return content != null && profanityFilter.contains(content);
  }

  private void validateField(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      return;
    }
    if (profanityFilter.contains(value)) {
      throw new CommentCustomException(
          CommentExceptionCode.INVALID_ARGUMENT,
          fieldName + "에 비속어 또는 금지어가 포함되어 있습니다.");
    }
  }
}
