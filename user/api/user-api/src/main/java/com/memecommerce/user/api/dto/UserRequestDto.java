package com.memecommerce.user.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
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
    @NotBlank(message = "전화번호는 필수 입력란입니다.")
    private String phoneNumber;         // updatable(예시)
    @NotBlank(message = "닉네임은 필수 입력란입니다.")
    private String nickname;
    @NotBlank(message = "주소는 필수 입력란입니다.")
    private String address;
    // 불가 항목들(클라이언트가 보내도 서버에서 무시): email, role, sub 등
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
      // Client에서 Server로 이동 (frontend에서 직접 계산해서 보내줌.)
      @NotBlank(message = "이미지/증명서 키는 필수 입력란입니다.")
      private String key;
      @NotBlank(message = "이미지/증명서의 컨텐츠타입은 필수 입력란입니다.")
      private String contentType;
      @Positive(message = "이미지/증명서의 사이즈는 0보다 커야 합니다.")
      @NotBlank(message = "이미지/증명서의 사이즈는 필수 입력란입니다.")
      private long size;
    }

    public boolean isNotNull(String field){
      if(field == null) return false;
      return true;
    }
  }
}
