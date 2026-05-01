package com.memecommerce.user.port.usecase.general.request;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.user.domain.entity.Role;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchRoleRequest {
  private final String sub;
  private final String role;
  private final List<S3ObjectMeta> s3ObjectMetas;

  public PatchRoleRequest(String sub, String role, List<S3ObjectMeta> s3ObjectMetas){
    DomainAssert.requireNonNull("sub", sub);
    DomainAssert.requireNonNull("role", role);
    if (!Role.isRole(role))
      throw new IllegalArgumentException("role does not exist");
    if (s3ObjectMetas == null || s3ObjectMetas.isEmpty())
      throw new IllegalArgumentException("certificate or image file not found");

    this.sub = sub;
    this.role = role;
    this.s3ObjectMetas = List.copyOf(s3ObjectMetas);
  }
}
