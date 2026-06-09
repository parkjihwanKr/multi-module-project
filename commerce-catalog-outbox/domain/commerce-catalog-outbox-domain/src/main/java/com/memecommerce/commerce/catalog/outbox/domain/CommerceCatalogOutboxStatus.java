package com.memecommerce.commerce.catalog.outbox.domain;

public enum CommerceCatalogOutboxStatus {
  PENDING,
  PROCESSING,
  PROCESSED,
  FAILED
}