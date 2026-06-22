package com.memecommerce.user.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class UserRequestDto {
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class PatchOneDto {
    @NotBlank(message = "실명은 필수 입력란입니다.")
    private String name;
    @NotBlank(message = "성별은 필수 입력값입니다.")
    @Pattern(
        regexp = "^(MALE|FEMALE|OTHER)$",
        message = "성별은 MALE, FEMALE, OTHER 중 하나여야 합니다.")
    private String gender;
    @NotBlank(message = "전화번호는 필수 입력란입니다.")
    private String phoneNumber;         // 수정 가능 항목 예시
    @NotBlank(message = "닉네임은 필수 입력란입니다.")
    private String nickname;
    @NotBlank(message = "주소는 필수 입력란입니다.")
    private String address;
    @NotBlank(message = "이메일은 필수 입력란입니다.")
    private String email;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class PatchRoleDto {
    @NotBlank(message = "변경할 역할은 필수 입력란입니다.")
    private String role;
    @NotBlank(message = "설명 및 메세지는 필수 입력란입니다.")
    private String message;
    @Valid
    @NotEmpty(message = "이미지/증명서는 필수 입력란입니다.")
    private List<FileMeta> fileMetas;

    @Getter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FileMeta {
      // 클라이언트에서 서버로 이동 (프론트엔드에서 직접 계산해서 보냄)
      @NotBlank(message = "이미지/증명서 키는 필수 입력란입니다.")
      private String key;
      @NotBlank(message = "이미지/증명서의 컨텐츠타입은 필수 입력란입니다.")
      private String contentType;
      @Positive(message = "이미지/증명서의 사이즈는 0보다 커야 합니다.")
      private long size;
    }

    public boolean isNotNull(String field){
      return field != null;
    }
  }
}
