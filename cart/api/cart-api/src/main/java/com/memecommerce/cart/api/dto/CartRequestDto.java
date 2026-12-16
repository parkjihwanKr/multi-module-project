package com.memecommerce.cart.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

public class CartRequestDto {

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CreateOneDto {

    @NotBlank(message = "장바구니 항목 타입은 필수입니다.")
    @Size(max = 50, message = "장바구니 항목 타입은 50자까지 가능합니다.")
    private final String itemType;

    @NotBlank(message = "장바구니 항목 ID는 필수입니다.")
    @Size(max = 100, message = "장바구니 항목 ID는 100자까지 가능합니다.")
    private final String itemId;

  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class DeletedListDto {
    @NotNull(message = "삭제할 아이디 리스트는 필수입니다.")
    private final List<String> itemIdList;
  }
}
