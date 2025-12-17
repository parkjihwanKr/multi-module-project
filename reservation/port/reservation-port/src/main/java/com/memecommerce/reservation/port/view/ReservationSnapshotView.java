package com.memecommerce.reservation.port.view;

import java.time.Instant;
import lombok.Getter;

@Getter
public final class ReservationSnapshotView {

  private final String reservationId; // 보통 orderId와 동일하게 사용
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String status;     // "HELD" / "CONFIRMED" / "RELEASED"
  private final Instant expiresAt; // hold 만료 시각

  public ReservationSnapshotView(
      String reservationId, String orderId, String productId,
      Long quantity, String status, Instant expiresAt) {
    this.reservationId = reservationId;
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
    this.status = status;
    this.expiresAt = expiresAt;
  }

  // ProductSnapshotView처럼 "선택적으로 빌더 제공" 패턴
  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private String reservationId;
    private String orderId;
    private String productId;
    private Long quantity;
    private String status;
    private Instant expiresAt;

    public Builder reservationId(String reservationId) {
      this.reservationId = reservationId;
      return this;
    }

    public Builder orderId(String orderId) {
      this.orderId = orderId;
      return this;
    }

    public Builder productId(String productId) {
      this.productId = productId;
      return this;
    }

    public Builder quantity(Long quantity) {
      this.quantity = quantity;
      return this;
    }

    public Builder status(String status) {
      this.status = status;
      return this;
    }

    public Builder expiresAt(Instant expiresAt) {
      this.expiresAt = expiresAt;
      return this;
    }

    public ReservationSnapshotView build() {
      return new ReservationSnapshotView(
          reservationId, orderId, productId, quantity, status, expiresAt);
    }
  }

  public static ReservationSnapshotView of(
      String reservationId, String orderId, String productId,
      Long quantity, String status, Instant expiresAt) {
    return ReservationSnapshotView.builder()
        .reservationId(reservationId)
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .status(status)
        .expiresAt(expiresAt)
        .build();
  }

}
