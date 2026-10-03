package com.memecommerce.order.infra.delivery.client;

import com.memecommerce.order.port.delivery.outbound.DeliveryTrackingOutboundPort;
import com.memecommerce.order.port.delivery.usecase.query.GetDeliveryTrackingQuery;
import com.memecommerce.order.port.delivery.usecase.result.DeliveryTrackingResult;
import java.util.HashMap;
import java.util.Map;

/** 스윗트래커의 테스트 운송장 응답을 재현하는 테스트 전용 fake. */
public final class FakeSweetTrackerDeliveryTrackingAdapterV1
    implements DeliveryTrackingOutboundPort {
  private final Map<String, DeliveryTrackingResult> responses = new HashMap<>();

  public FakeSweetTrackerDeliveryTrackingAdapterV1 delivered(
      String carrierCode, String trackingNumber) {
    responses.put(
        key(carrierCode, trackingNumber),
        new DeliveryTrackingResult(carrierCode, trackingNumber, true, "6"));
    return this;
  }

  public FakeSweetTrackerDeliveryTrackingAdapterV1 inTransit(
      String carrierCode, String trackingNumber) {
    responses.put(
        key(carrierCode, trackingNumber),
        new DeliveryTrackingResult(carrierCode, trackingNumber, false, "5"));
    return this;
  }

  @Override
  public DeliveryTrackingResult getTracking(GetDeliveryTrackingQuery query) {
    DeliveryTrackingResult result =
        responses.get(key(query.getCarrierCode(), query.getTrackingNumber()));
    if (result == null) {
      return new DeliveryTrackingResult(
          query.getCarrierCode(), query.getTrackingNumber(), false, "NOT_FOUND");
    }
    return result;
  }

  private static String key(String carrierCode, String trackingNumber) {
    return carrierCode + "#" + trackingNumber;
  }
}
