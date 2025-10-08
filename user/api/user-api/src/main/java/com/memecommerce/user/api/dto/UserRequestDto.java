package com.memecommerce.user.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.memecommerce.user.domain.entity.UserView;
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
  public static class UpdateOneDto {
    public String name;          // updatable
    public String phone;         // updatable(예시)
    public String id;            // nickname
    public String address;       // address
    // 불가 항목들(클라이언트가 보내도 서버에서 무시): email, role, sub 등

    public boolean isNoOp() {
      return name == null && phone == null && id == null && address == null;
    }

    public UserView toUserView(){
      return UserView.builder()
          .name(name)
          .phone(phone)
          .id(id)
          .address(address)
          .build();
    }
  }
}
