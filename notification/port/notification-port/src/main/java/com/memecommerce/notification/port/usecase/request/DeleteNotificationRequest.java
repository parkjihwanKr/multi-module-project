package com.memecommerce.notification.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notification.port.contract.NotificationAssert;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteNotificationRequest {

  private final List<String> idList;
  private final String sub;
  private final String reason;
  private final Instant requestedAt;
  private final String idempotencyKey;

  @Builder
  private DeleteNotificationRequest(
      List<String> idList,
      String sub,
      String reason,
      Instant requestedAt,
      String idempotencyKey
  ){
    this.idList = NotificationAssert.requireIdList(idList);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.reason = reason;
    this.requestedAt = requestedAt;
    this.idempotencyKey = idempotencyKey;
  }

  public static DeleteNotificationRequest of(
      List<String> idList,
      String sub,
      String reason,
      Instant requestedAt,
      String idempotencyKey
  ){
    return DeleteNotificationRequest.builder()
        .idList(idList)
        .sub(sub)
        .reason(reason)
        .requestedAt(requestedAt)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
