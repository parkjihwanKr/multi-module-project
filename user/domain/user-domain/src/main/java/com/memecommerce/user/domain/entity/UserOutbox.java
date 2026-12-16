package com.memecommerce.user.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** User 상태 변경과 함께 저장되는 전달 보장용 outbox item. */
public final class UserOutbox {
  private final String outboxId;
  private final UserOutboxEventType eventType;
  private final String userId;
  private final String userSub;
  private final String pubId;
  private final String ownerNickname;
  private final Instant occurredAt;

  private UserOutbox(
      String outboxId, UserOutboxEventType eventType, String userId, String userSub,
      String pubId, String ownerNickname, Instant occurredAt) {
    this.outboxId = requireText("outboxId", outboxId);
    this.eventType = Objects.requireNonNull(eventType, "eventType은 필수입니다.");
    this.userId = requireText("userId", userId);
    this.userSub = requireText("userSub", userSub);
    this.pubId = pubId;
    this.ownerNickname = ownerNickname;
    this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt은 필수입니다.");
  }

  public static UserOutbox touchLogin(String userId, String userSub, String nickname, Instant occurredAt) {
    return new UserOutbox(UUID.randomUUID().toString(), UserOutboxEventType.TOUCH_LOGIN,
        userId, userSub, null, nickname, occurredAt);
  }

  public static UserOutbox patchNickname(
      String userId, String userSub, String pubId, String nickname, Instant occurredAt) {
    return new UserOutbox(UUID.randomUUID().toString(), UserOutboxEventType.PATCH_NICKNAME,
        userId, userSub, requireText("pubId", pubId), nickname, occurredAt);
  }

  public static UserOutbox softDelete(String userId, String userSub, String nickname, Instant occurredAt) {
    return new UserOutbox(UUID.randomUUID().toString(), UserOutboxEventType.SOFT_DELETE,
        userId, userSub, null, nickname, occurredAt);
  }

  public String getOutboxId() { return outboxId; }
  public UserOutboxEventType getEventType() { return eventType; }
  public String getUserId() { return userId; }
  public String getUserSub() { return userSub; }
  public String getPubId() { return pubId; }
  public String getOwnerNickname() { return ownerNickname; }
  public Instant getOccurredAt() { return occurredAt; }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + "은 필수입니다.");
    return value;
  }
}
