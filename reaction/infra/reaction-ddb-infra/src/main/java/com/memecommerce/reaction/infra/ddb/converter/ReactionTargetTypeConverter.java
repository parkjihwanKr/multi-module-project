package com.memecommerce.reaction.infra.ddb.converter;

import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class ReactionTargetTypeConverter
    implements AttributeConverter<ReactionTargetType> {

  @Override
  public AttributeValue transformFrom(ReactionTargetType input) {
    // 1) 도메인 Enum 값을 DynamoDB String Attribute로 변환
    if (input == null) return AttributeValue.builder().nul(true).build();

    // 2) Enum의 code 값을 저장 값으로 사용
    return AttributeValue.builder()
        .s(input.getCode())
        .build();
  }

  @Override
  public ReactionTargetType transformTo(AttributeValue input) {
    // 1) DynamoDB NULL Attribute 처리
    if (input == null || Boolean.TRUE.equals(input.nul())) return null;

    // 2) DynamoDB String Attribute를 도메인 Enum으로 변환
    return ReactionTargetType.from(input.s());
  }

  @Override
  public EnhancedType<ReactionTargetType> type() {
    // 1) Converter가 담당하는 Java 타입 선언
    return EnhancedType.of(ReactionTargetType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    // 1) DynamoDB 저장 타입 선언
    return AttributeValueType.S;
  }
}