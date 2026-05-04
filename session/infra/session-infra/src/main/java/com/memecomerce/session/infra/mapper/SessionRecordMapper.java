package com.memecomerce.session.infra.mapper;

import com.memecomerce.session.infra.constants.SessionDbConstants;
import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class SessionRecordMapper {
  private SessionRecordMapper() {}

  public static Map<String, AttributeValue> toItem(Session session) {
    if (session == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, "session");
    }

    Map<String, AttributeValue> item = new HashMap<>();
    putS(item, SessionDbConstants.USER_SUB, session.getUserSub());
    putS(item, SessionDbConstants.SESSION_TYPE, session.getSessionType().getCode());
    putS(item, SessionDbConstants.SESSION_ID, session.getSessionId());
    putS(item, SessionDbConstants.REFRESH_TOKEN, session.getRefreshToken());
    putN(item, SessionDbConstants.CREATED_AT, session.getCreatedAt());
    putN(item, SessionDbConstants.UPDATED_AT, session.getUpdatedAt());
    putN(item, SessionDbConstants.EXPIRES_AT, session.getExpiresAt());
    return item;
  }

  public static Session toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      throw new SessionCustomException(SessionExceptionCode.NOT_FOUND);
    }

    return Session.Builder.builder()
        .userSub(requiredS(item, SessionDbConstants.USER_SUB))
        .sessionType(SessionType.fromCode(requiredS(item, SessionDbConstants.SESSION_TYPE)))
        .sessionId(requiredS(item, SessionDbConstants.SESSION_ID))
        .refreshToken(requiredS(item, SessionDbConstants.REFRESH_TOKEN))
        .createdAt(requiredInstant(item, SessionDbConstants.CREATED_AT))
        .updatedAt(requiredInstant(item, SessionDbConstants.UPDATED_AT))
        .expiresAt(requiredInstant(item, SessionDbConstants.EXPIRES_AT))
        .build();
  }

  private static void putS(Map<String, AttributeValue> item, String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, fieldName);
    }
    item.put(fieldName, AttributeValue.fromS(value));
  }

  private static void putN(Map<String, AttributeValue> item, String fieldName, Instant value) {
    if (value == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, fieldName);
    }
    item.put(fieldName, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
  }

  private static String requiredS(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.s() == null || value.s().isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, fieldName);
    }
    return value.s();
  }

  private static Instant requiredInstant(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.n() == null || value.n().isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, fieldName);
    }
    return Instant.ofEpochMilli(Long.parseLong(value.n()));
  }
}
