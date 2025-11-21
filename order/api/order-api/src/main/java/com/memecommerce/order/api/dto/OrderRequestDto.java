package com.memecommerce.order.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.annotations.NotNull;

public class OrderRequestDto {
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotNull @Min(1)
    private Long quantity;

    // 중복 방지
    @NotBlank @Size(max = 64)
    private String idempotencyKey;

    @Size(max = 32)
    private String productStatus;
  }
}
