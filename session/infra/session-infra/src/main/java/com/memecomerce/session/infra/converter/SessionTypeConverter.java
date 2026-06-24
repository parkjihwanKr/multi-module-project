package com.memecomerce.session.infra.converter;

import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class SessionTypeConverter implements AttributeConverter<SessionType> {
  @Override
  public AttributeValue transformFrom(SessionType r) {
    if (r == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "sessionType");
    }
    return AttributeValue.fromS(r.getCode());
  }
  @Override
  public SessionType transformTo(AttributeValue av) {
    if (av == null || av.s() == null || av.s().isBlank()) {
      throw new SessionCustomException(
          SessionExceptionCode.INVALID_STORED_SESSION, "sessionType");
    }
    try {
      return SessionType.fromCode(av.s());
    } catch (SessionCustomException e) {
      throw new SessionCustomException(
          SessionExceptionCode.INVALID_STORED_SESSION, "sessionType", e);
    }
  }
  @Override public EnhancedType<SessionType> type() { return EnhancedType.of(SessionType.class); }
  @Override public AttributeValueType attributeValueType() { return AttributeValueType.S; }
}
