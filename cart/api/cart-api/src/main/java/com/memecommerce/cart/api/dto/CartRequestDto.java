package com.memecommerce.cart.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class CartRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {

    @NotBlank(message = "장바구니 항목 타입은 필수입니다.")
    @Size(max = 50, message = "장바구니 항목 타입은 50자까지 가능합니다.")
    private String itemType;

    @NotBlank(message = "장바구니 항목 ID는 필수입니다.")
    @Size(max = 100, message = "장바구니 항목 ID는 100자까지 가능합니다.")
    private String itemId;

    @NotNull(message = "장바구니 수량은 필수입니다.")
    @Positive(message = "장바구니 수량은 1 이상이어야 합니다.")
    private Long quantity;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchQuantityDto {

    @NotNull(message = "변경할 수량은 필수입니다.")
    @Positive(message = "변경할 수량은 1 이상이어야 합니다.")
    private Long quantity;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchSelectedDto {

    @NotNull(message = "선택 여부는 필수입니다.")
    private Boolean selected;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class DeletedListDto {
    @NotNull(message = "삭제할 아이디 리스트는 필수입니다.")
    private List<String> itemIdList;
  }
}