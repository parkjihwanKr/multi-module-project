package com.memecommerce.user.api.converter;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.user.api.dto.UserRequestDto.PatchOneDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.contract.usecase.request.CheckNicknameRequest;
import com.memecommerce.user.contract.usecase.request.PatchRoleRequest;
import com.memecommerce.user.contract.usecase.request.PatchUserRequest;
import com.memecommerce.user.contract.usecase.request.SoftDeleteOrRestoreRequest;
import java.util.List;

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

  public static PatchUserRequest toPatchRequest(
      String sub, PatchOneDto dto){
    return PatchUserRequest.of(
        sub, dto.getName(), dto.getGender(), dto.getNickname(),
        dto.getPhoneNumber(), dto.getAddress(), dto.getEmail());
  }

  public static SoftDeleteOrRestoreRequest toSoftDeleteOrRestoreRequest(String sub, boolean flags) {
    return SoftDeleteOrRestoreRequest.of(sub, flags);
  }

  public static CheckNicknameRequest checkNicknameRequest(String sub, String id, String nickname){
    return CheckNicknameRequest.of(sub, id, nickname);
  }
}
