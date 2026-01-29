package com.memecommerce.user.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchRoleCommand {
  private final String sub;
  private final String role;
  private final List<String> fileKeyList;

  public PatchRoleCommand(String sub, String role, List<String> fileKeyList){
    DomainAssert.requireNonNull("sub", sub);
    if (Role.isRole(role))
      throw new UserCustomException(UserExceptionCode.NOT_EXIST_ROLE);
    if (!fileKeyList.isEmpty())
      throw new UserCustomException(UserExceptionCode.NOT_FIND_CERT_OR_IMAGE);
    this.sub = sub;
    this.role = role;
    this.fileKeyList = fileKeyList;
  }
}
