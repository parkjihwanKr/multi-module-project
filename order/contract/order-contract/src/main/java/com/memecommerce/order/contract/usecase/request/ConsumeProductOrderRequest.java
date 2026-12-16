package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;

public record ConsumeProductOrderRequest(String messageBody, int receiveCount) {
  public ConsumeProductOrderRequest {
    ValidationAssert.requireNonBlank("messageBody", messageBody);
    ValidationAssert.requirePositive("receiveCount", receiveCount);
  }

  public static ConsumeProductOrderRequest of(String messageBody, int receiveCount) {
    return new ConsumeProductOrderRequest(messageBody, receiveCount);
  }
}
