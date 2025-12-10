package com.memecommerce.order.infra.exception;

public class OrderQueuePublishException extends RuntimeException {
  public OrderQueuePublishException(String message, Throwable cause) {
    super(message, cause);
  }
}