package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;

public record ConsumeEmojiItemOrderRequest(String messageBody, int receiveCount) {
  public ConsumeEmojiItemOrderRequest {
    ValidationAssert.requireNonBlank("messageBody", messageBody);
    ValidationAssert.requirePositive("receiveCount", receiveCount);
  }

  public static ConsumeEmojiItemOrderRequest of(String messageBody, int receiveCount) {
    return new ConsumeEmojiItemOrderRequest(messageBody, receiveCount);
  }
}
