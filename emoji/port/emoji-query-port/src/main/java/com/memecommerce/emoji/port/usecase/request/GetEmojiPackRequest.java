package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiPackRequest {
  private final String id;
  private final String sub;
  private final String role;

  @Builder
  public GetEmojiPackRequest(String id, String sub, String role) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role == null || role.isBlank() ? null : role.trim();
  }

  public static GetEmojiPackRequest of(String id, String sub, String role) {
    return GetEmojiPackRequest.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .build();
  }
}
