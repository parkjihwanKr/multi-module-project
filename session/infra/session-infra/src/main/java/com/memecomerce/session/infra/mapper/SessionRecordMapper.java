package com.memecomerce.session.infra.mapper;

import com.memecomerce.session.infra.constants.SessionDbConstants;
import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.port.usecase.snapshot.SessionAuthorizationSnapshot;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class SessionRecordMapper {
  private SessionRecordMapper() {}

  public static Map<String, AttributeValue> toItem(Session session) {
    if (session == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "session");
    }

    Map<String, AttributeValue> item = new HashMap<>();
    putS(item, SessionDbConstants.USER_SUB, session.getUserSub());
    if (session.getSessionType() == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "sessionType");
    }
    putS(item, SessionDbConstants.SESSION_TYPE, session.getSessionType().getCode());
    putS(item, SessionDbConstants.SESSION_ID, session.getSessionId());
    putS(item, SessionDbConstants.REFRESH_TOKEN, session.getRefreshToken());
    putS(item, SessionDbConstants.ROLE, session.getRole());
    putS(item, SessionDbConstants.PUB_ID, session.getPubId());
    putS(item, SessionDbConstants.NICKNAME, session.getNickname());
    putN(item, SessionDbConstants.CREATED_AT, session.getCreatedAt());
    putN(item, SessionDbConstants.UPDATED_AT, session.getUpdatedAt());
    putN(item, SessionDbConstants.EXPIRES_AT, session.getExpiresAt());
    return item;
  }

  public static Session toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_STORED_SESSION, "item");
    }

    return Session.builder()
        .userSub(requiredS(item, SessionDbConstants.USER_SUB))
        .sessionType(requiredSessionType(item))
        .sessionId(requiredS(item, SessionDbConstants.SESSION_ID))
        .refreshToken(requiredS(item, SessionDbConstants.REFRESH_TOKEN))
        .role(requiredS(item, SessionDbConstants.ROLE))
        .pubId(requiredS(item, SessionDbConstants.PUB_ID))
        .nickname(requiredS(item, SessionDbConstants.NICKNAME))
        .createdAt(requiredInstant(item, SessionDbConstants.CREATED_AT))
        .updatedAt(requiredInstant(item, SessionDbConstants.UPDATED_AT))
        .expiresAt(requiredInstant(item, SessionDbConstants.EXPIRES_AT))
        .build();
  }

  public static SessionAuthorizationSnapshot toAuthorizationSnapshot(
      Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_STORED_SESSION, "item");
    }
    return SessionAuthorizationSnapshot.builder()
        .sub(requiredS(item, SessionDbConstants.USER_SUB))
        .role(requiredS(item, SessionDbConstants.ROLE))
        .pubId(requiredS(item, SessionDbConstants.PUB_ID))
        .nickname(requiredS(item, SessionDbConstants.NICKNAME))
        .sessionType(requiredS(item, SessionDbConstants.SESSION_TYPE))
        .expiresAt(requiredInstant(item, SessionDbConstants.EXPIRES_AT))
        .build();
  }

  private static void putS(Map<String, AttributeValue> item, String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
    item.put(fieldName, AttributeValue.fromS(value));
  }

  private static void putN(Map<String, AttributeValue> item, String fieldName, Instant value) {
    if (value == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
    item.put(fieldName, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
  }

  private static String requiredS(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.s() == null || value.s().isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_STORED_SESSION, fieldName);
    }
    return value.s();
  }

  private static Instant requiredInstant(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.n() == null || value.n().isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_STORED_SESSION, fieldName);
    }
    try {
      return Instant.ofEpochMilli(Long.parseLong(value.n()));
    } catch (NumberFormatException | java.time.DateTimeException e) {
      throw new SessionCustomException(
          SessionExceptionCode.INVALID_STORED_SESSION, fieldName, e);
    }
  }

  private static SessionType requiredSessionType(Map<String, AttributeValue> item) {
    try {
      return SessionType.fromCode(requiredS(item, SessionDbConstants.SESSION_TYPE));
    } catch (SessionCustomException e) {
      throw new SessionCustomException(
          SessionExceptionCode.INVALID_STORED_SESSION,
          SessionDbConstants.SESSION_TYPE,
          e);
    }
  }
}
