package com.memecommerce.meme.domain.factory;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import java.time.Instant;
import java.util.UUID;

public class MemeFactoryV2 {

  // 1) 최초 밈 생성
  public Meme create(
      String name,
      String description,
      boolean allowDerivative,
      boolean allowCommercialUse,
      Instant now) {

    validateRequired("name", name);
    validateRequired("description", description);
    validateRequired("now", now);

    return Meme.builder()
        .id(UUID.randomUUID().toString())
        .name(name)
        .description(description)
        .highlight(false)
        .status(MemeStatus.REGISTERED)
        .allowDerivative(allowDerivative)
        .allowCommercialUse(allowCommercialUse)
        .ver(1L)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(false)
        .deletedAt(null)
        .build();
  }

  private void validateRequired(String fieldName, Object value) {
    if (value == null) {
      throw new IllegalArgumentException(fieldName + " is required.");
    }

    if (value instanceof String str && str.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required.");
    }
  }
}