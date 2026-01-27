package com.memecommerce.file.infra.outbox;

public enum FileOutboxStatus {
  PENDING, PROCESSING, DONE, FAILED;
}