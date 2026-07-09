package com.memecommerce.product.app.crud.cleanup;

import com.memecommerce.file.port.export.usecase.command.product.EnqueueProductFileCleanupCommand;

public record ProductFileWork(
    EnqueueProductFileCleanupCommand cleanupHandle
) {
  public static ProductFileWork of(EnqueueProductFileCleanupCommand cleanupHandle) {
    return new ProductFileWork(cleanupHandle);
  }

  public static ProductFileWork empty(String ownerSub) {
    return new ProductFileWork(EnqueueProductFileCleanupCommand.of(ownerSub));
  }

  public boolean hasCleanupTarget() {
    return cleanupHandle != null && !cleanupHandle.isEmpty();
  }
}