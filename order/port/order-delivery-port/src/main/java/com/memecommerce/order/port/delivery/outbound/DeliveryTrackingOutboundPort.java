package com.memecommerce.order.port.delivery.outbound;

import com.memecommerce.order.port.delivery.usecase.query.GetDeliveryTrackingQuery;
import com.memecommerce.order.port.delivery.usecase.result.DeliveryTrackingResult;

/** 배송사별 조회 응답을 내부 배송 상태로 정규화한다. */
public interface DeliveryTrackingOutboundPort {
  DeliveryTrackingResult getTracking(GetDeliveryTrackingQuery query);
}
