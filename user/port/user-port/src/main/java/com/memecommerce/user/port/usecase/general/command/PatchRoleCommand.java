package com.memecommerce.user.port.usecase.general.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.types.S3ObjectMeta;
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
  private final List<S3ObjectMeta> s3ObjectMetas;

  public PatchRoleCommand(String sub, String role, List<S3ObjectMeta> s3ObjectMetas){
    DomainAssert.requireNonNull("sub", sub);
    DomainAssert.requireNonNull("role", role);
    if (!Role.isRole(role))
      throw new UserCustomException(UserExceptionCode.NOT_EXIST_ROLE);
    if (s3ObjectMetas == null || s3ObjectMetas.isEmpty())
      throw new UserCustomException(UserExceptionCode.NOT_FIND_CERT_OR_IMAGE);

    this.sub = sub;
    this.role = role;
    this.s3ObjectMetas = List.copyOf(s3ObjectMetas);
  }
}
