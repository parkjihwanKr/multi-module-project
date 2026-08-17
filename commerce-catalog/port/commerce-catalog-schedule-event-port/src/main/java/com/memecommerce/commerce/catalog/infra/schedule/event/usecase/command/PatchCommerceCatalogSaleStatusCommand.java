package com.memecommerce.commerce.catalog.infra.schedule.event.usecase.command;

public final class PatchCommerceCatalogSaleStatusCommand {
  private final String sourceType;
  private final String sourceId;

  private PatchCommerceCatalogSaleStatusCommand(String sourceType, String sourceId) {
    this.sourceType = requireText("sourceType", sourceType);
    this.sourceId = requireText("sourceId", sourceId);
  }

  public static PatchCommerceCatalogSaleStatusCommand of(String sourceType, String sourceId) {
    return new PatchCommerceCatalogSaleStatusCommand(sourceType, sourceId);
  }

  public String getSourceType() {
    return sourceType;
  }

  public String getSourceId() {
    return sourceId;
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }
}
