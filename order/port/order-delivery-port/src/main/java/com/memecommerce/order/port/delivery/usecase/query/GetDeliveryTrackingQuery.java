package com.memecommerce.order.port.delivery.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;

public final class GetDeliveryTrackingQuery {
  private final String carrierCode;
  private final String trackingNumber;

  public GetDeliveryTrackingQuery(String carrierCode, String trackingNumber) {
    this.carrierCode = ValidationAssert.requireNonBlank("carrierCode", carrierCode);
    this.trackingNumber = ValidationAssert.requireNonBlank("trackingNumber", trackingNumber);
  }

  public String getCarrierCode() {
    return carrierCode;
  }

  public String getTrackingNumber() {
    return trackingNumber;
  }
}
