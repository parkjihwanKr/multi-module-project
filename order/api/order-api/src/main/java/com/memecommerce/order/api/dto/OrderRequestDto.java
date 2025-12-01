package com.memecommerce.order.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class OrderRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {

    @NotBlank(message = "orderId는 필수 입력란입니다.")
    private String orderId;

    @NotBlank(message = "productId는 필수 입력란입니다.")
    private String productId;

    @NotBlank(message = "paymentKey는 필수 입력란입니다.")
    private String paymentKey;

    @NotNull(message = "amount는 필수 입력란입니다.")
    @Positive(message = "amount는 양수만 가능합니다.")
    private Long amount;

    @NotNull(message = "quantity는 필수 입력란입니다.")
    @Positive(message = "quantity는 양수만 가능합니다.")
    private Long quantity;

    @Size(max = 32, message = "paymentMethod는 최대 32자까지 가능합니다.")
    private String paymentMethod;

    @Size(max = 32, message = "paymentProvider는 최대 32자까지 가능합니다.")
    private String paymentProvider;

    @Size(max = 255, message = "memo는 최대 255자까지 가능합니다.")
    private String memo;
  }
}