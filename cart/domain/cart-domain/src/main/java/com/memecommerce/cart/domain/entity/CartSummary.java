package com.memecommerce.cart.domain.entity;

import java.time.Instant;
import java.util.Objects;
import lombok.Builder;

public final class CartSummary {
  public static final String ID_PREFIX = "CART_SUMMARY#";

  private final String id;
  private final String userSub;
  private final int totalCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private CartSummary(
      String id,
      String userSub,
      int totalCount,
      Instant createdAt,
      Instant updatedAt) {
    this.id = requireText(id, "장바구니 요약 ID는 필수입니다.");
    this.userSub = requireText(userSub, "사용자 식별자는 필수입니다.");

    if (totalCount < 0) {
      throw new IllegalArgumentException("장바구니 총 수량은 0 이상이어야 합니다.");
    }

    this.totalCount = totalCount;
    this.createdAt = Objects.requireNonNull(createdAt, "생성일시는 필수입니다.");
    this.updatedAt = Objects.requireNonNull(updatedAt, "수정일시는 필수입니다.");
  }

  public static CartSummary of(
      String id,
      String userSub,
      int totalCount,
      Instant createdAt,
      Instant updatedAt) {
    return new CartSummary(id, userSub, totalCount, createdAt, updatedAt);
  }

  public static CartSummary create(
      String userSub,
      Instant now) {
    String normalizedUserSub = requireText(userSub, "사용자 식별자는 필수입니다.");
    Instant normalizedNow = Objects.requireNonNull(now, "생성일시는 필수입니다.");

    return new CartSummary(
        idOf(normalizedUserSub),
        normalizedUserSub,
        0,
        normalizedNow,
        normalizedNow);
  }

  public static String idOf(String userSub) {
    return ID_PREFIX + requireText(userSub, "사용자 식별자는 필수입니다.");
  }

  public String getId() {
    return id;
  }

  public String getUserSub() {
    return userSub;
  }

  public int getTotalCount() {
    return totalCount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  private static String requireText(String value, String message) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(message);
    }
    return value;
  }
}