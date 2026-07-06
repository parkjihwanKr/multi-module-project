package com.memecommerce.post.infra.export.validator;

import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;

public class PostOutboundValidator {
  public void validateGetById(String id) {
    requireNonBlank(id);
  }

  private static void requireNonBlank(String value) {
    if (value == null || value.isBlank()) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
  }
}
