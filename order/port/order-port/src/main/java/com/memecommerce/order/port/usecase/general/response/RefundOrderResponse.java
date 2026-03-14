package com.memecommerce.order.port.usecase.general.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundOrderResponse {
  private final String orderId;
  private final String outboxId;
  private final String productId;
  private final String idempotencyKey;
  private final String status;    // 변경된 상태 -> 무조건 : REFUND 상태가 성공 상태

  public static RefundOrderResponse from(){
    return RefundOrderResponse.builder()
        .build();
  } 
}
