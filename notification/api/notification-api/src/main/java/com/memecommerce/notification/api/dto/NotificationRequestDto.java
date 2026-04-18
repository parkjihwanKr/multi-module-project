package com.memecommerce.notification.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class NotificationRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class DeleteDto {
    @NotNull(message = "idList는 필수입니다.")
    private List<String> idList;
  }
}
