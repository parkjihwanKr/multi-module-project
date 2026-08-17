package com.memecommerce.commerce.catalog.contract.usecase.request;

import java.time.Instant;

public final class ProcessCommerceCatalogSaleScheduleRequest {
  private final String sourceType;
  private final String sourceId;
  private final String action;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  private ProcessCommerceCatalogSaleScheduleRequest(
      String sourceType, String sourceId, String action, Instant saleStartAt, Instant saleEndAt) {
    this.sourceType = text("sourceType", sourceType);
    this.sourceId = text("sourceId", sourceId);
    this.action = text("action", action);
    this.saleStartAt = required("saleStartAt", saleStartAt);
    this.saleEndAt = required("saleEndAt", saleEndAt);
  }

  public static ProcessCommerceCatalogSaleScheduleRequest of(
      String sourceType, String sourceId, String action, Instant saleStartAt, Instant saleEndAt) {
    return new ProcessCommerceCatalogSaleScheduleRequest(sourceType, sourceId, action, saleStartAt, saleEndAt);
  }

  public String getSourceType() { return sourceType; }
  public String getSourceId() { return sourceId; }
  public String getAction() { return action; }
  public Instant getSaleStartAt() { return saleStartAt; }
  public Instant getSaleEndAt() { return saleEndAt; }

  private static String text(String name, String value) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
    return value;
  }
  private static <T> T required(String name, T value) {
    if (value == null) throw new IllegalArgumentException(name + " must not be null");
    return value;
  }
}
