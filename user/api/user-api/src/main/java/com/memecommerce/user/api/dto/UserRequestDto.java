package com.memecommerce.user.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.UserView;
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
    private String name;
    private String phoneNumber;         // updatable(예시)
    private String nickname;            // nickname
    private String address;       // address
    // 불가 항목들(클라이언트가 보내도 서버에서 무시): email, role, sub 등

    public boolean isNoOp() {
      return name == null && phoneNumber == null && nickname == null && address == null;
    }

    public UserView toUserView(){
      return UserView.builder()
          .name(name)
          .phoneNumber(phoneNumber)
          .nickname(nickname)
          .address(address)
          .build();
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class PatchRoleDto {
    private String role;
    private String message;
    private List<FileMeta> fileMetas;

    @Getter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FileMeta {
      private String key;
      private String contentType;
      private long size;
    }

    public boolean isNotNull(String field){
      if(field == null) return false;
      return true;
    }
  }
}
