package com.memecommerce.user.infra.ddb.converter;

import com.memecommerce.user.domain.entity.Role;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class RoleAuthorityConverter implements AttributeConverter<Role> {
  @Override
  public AttributeValue transformFrom(Role r) {
    return AttributeValue.fromS(r == null ? null : r.getAuthority()); // 저장: "ROLE_USER"
  }
  @Override
  public Role transformTo(AttributeValue av) {
    String s = av.s();
    return s == null ? null : Role.fromAuthority(s); // 로드: "ROLE_USER" → Role.USER
  }
  @Override public EnhancedType<Role> type() { return EnhancedType.of(Role.class); }
  @Override public AttributeValueType attributeValueType() { return AttributeValueType.S; }
}
