package com.memecommerce.user.port.usecase.general.query;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchUserQuery {
  private final String sub;
  private final String address;
  private final String email;
  private final String phoneNumber;
  private final String nickname;
  private final String name;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private PatchUserQuery(
      String sub, String address, String email,
      String phoneNumber, String nickname, String name,
      Instant createdAt, Instant updatedAt){
    this.sub = sub;
    this.address = address;
    this.email = email;
    this.phoneNumber = phoneNumber;
    this.nickname = nickname;
    this.name = name;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static PatchUserQuery from(PatchUserRequest request, Instant now){
    return PatchUserQuery.builder()
        .sub(request.getSub())
        .name(request.getName())
        .nickname(request.getNickname())
        .email(request.getEmail())
        .address(request.getAddress())
        .createdAt(now)
        .updatedAt(now)
        .build();
  }
}
