package com.memecommerce.commerce.catalog.outbox.domain.entity;

public enum CommerceCatalogOutboxStatus {
  PENDING,
  PROCESSING,
  PROCESSED,
  FAILED
}