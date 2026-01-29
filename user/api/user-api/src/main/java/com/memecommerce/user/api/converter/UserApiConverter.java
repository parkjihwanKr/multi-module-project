package com.memecommerce.user.api.converter;

import com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto;
import com.memecommerce.user.port.usecase.command.PatchRoleCommand;
import java.util.List;

public class UserApiConverter {
  private UserApiConverter(){}

  public static PatchRoleCommand toPatchRoleCommand(
      String sub, PatchRoleDto dto, List<String> fileKeyList){
    return PatchRoleCommand.builder()
        .role(dto.getRole())
        .sub(sub)
        .fileKeyList(fileKeyList)
        .build();
  }
}
