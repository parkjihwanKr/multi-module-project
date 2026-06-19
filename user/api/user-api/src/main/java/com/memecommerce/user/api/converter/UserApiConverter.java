package com.memecommerce.user.api.converter;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.user.api.dto.UserRequestDto.PatchOneDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.port.usecase.general.request.PatchRoleRequest;
import com.memecommerce.user.port.usecase.general.request.AuthCallbackRequest;
import com.memecommerce.user.port.usecase.general.request.LogoutRequest;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
import com.memecommerce.user.port.usecase.general.request.RefreshRequest;
import com.memecommerce.user.port.usecase.general.request.SoftDeleteOrRestoreRequest;
import java.util.List;
import java.util.Map;

public class UserApiConverter {
  private UserApiConverter(){}

  public static PatchRoleRequest toPatchRoleCommand(
      String sub, PatchRoleDto dto){
    return PatchRoleRequest.builder()
        .role(dto.getRole())
        .sub(sub)
        .s3ObjectMetas(fromList(dto.getFileMetas()))
        .build();
  }

  public static S3ObjectMeta fromFileMeta(PatchRoleDto.FileMeta fileMeta){
    return S3ObjectMeta.builder()
        .key(fileMeta.getKey())
        .contentType(fileMeta.getContentType())
        .size(fileMeta.getSize())
        .build();
  }

  public static List<S3ObjectMeta> fromList(List<PatchRoleDto.FileMeta> fileMetas){
    return fileMetas.stream().map(UserApiConverter::fromFileMeta).toList();
  }

  public static PostConfirmRequest toPostConfirmRequest(
      String sub,
      String email,
      String nickname,
      String name,
      String gender,
      String phoneNumber,
      String address,
      String identitiesJson){
    return PostConfirmRequest.builder()
        .sub(sub)
        .email(email)
        .nickname(nickname)
        .name(name)
        .gender(gender)
        .phoneNumber(phoneNumber)
        .address(address)
        .identitiesJson(identitiesJson)
        .build();
  }

  public static AuthCallbackRequest toAuthCallbackRequest(
      Map<String, String> queryParam, String funcVer, long startNano){
    return AuthCallbackRequest.builder()
        .queryParams(queryParam)
        .functionVersion(funcVer)
        .startNano(startNano)
        .build();
  }

  public static LogoutRequest toLogoutRequest(
      String sessionId, String refreshToken) {
    return LogoutRequest.of(
        sessionId, refreshToken);
  }

  public static RefreshRequest toRefreshRequest(String sessionId) {
    return RefreshRequest.builder().sessionId(sessionId).build();
  }

  public static PatchUserRequest toPatchRequest(
      String sub, PatchOneDto dto){
    return PatchUserRequest.of(
        sub, dto.getName(), dto.getNickname(),
        dto.getPhoneNumber(), dto.getAddress(), dto.getEmail());
  }

  public static SoftDeleteOrRestoreRequest toSoftDeleteOrRestoreRequest(String sub, boolean flags) {
    return SoftDeleteOrRestoreRequest.of(sub, flags);
  }
}
