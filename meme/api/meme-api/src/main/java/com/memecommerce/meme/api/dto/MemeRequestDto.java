package com.memecommerce.meme.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class MemeRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateDto {
    @NotBlank(message = "name은 필수입니다.")
    @Size(max = 20, message = "name은 20자 내로 사용해야합니다.")
    private String name;

    @NotBlank(message = "description은 필수입니다.")
    @Size(max = 100, message = "description은 100자 내로 사용해야합니다.")
    private String description;

    @NotNull(message = "allowDerivative는 필수입니다.")
    private Boolean allowDerivative;

    @NotNull(message = "allowCommercialUse는 필수입니다.")
    private Boolean allowCommercialUse;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchDto {
    @NotBlank(message = "name은 필수입니다.")
    @Size(max = 20, message = "name은 20자 내로 사용해야합니다.")
    private String name;

    @NotBlank(message = "description은 필수입니다.")
    @Size(max = 100, message = "description은 100자 내로 사용해야합니다.")
    private String description;
  }
}