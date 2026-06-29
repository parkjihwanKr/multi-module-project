package com.memecommerce.memeemoji.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalResponse {
  private final String id;
  private final String status;
  private final String updatedAt;

  @Builder
  private ApproveMemeEmojiFinalResponse(String id, String status, String updatedAt) {
    this.id = id;
    this.status = status;
    this.updatedAt = updatedAt;
  }

  public static ApproveMemeEmojiFinalResponse of(
      String id, String status, String updatedAt) {
    return ApproveMemeEmojiFinalResponse.builder()
        .id(id)
        .status(status)
        .updatedAt(updatedAt)
        .build();
  }
}
