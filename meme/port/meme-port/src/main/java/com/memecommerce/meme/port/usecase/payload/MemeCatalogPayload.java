package com.memecommerce.meme.port.usecase.payload;

import java.util.List;

/** Public meme.json document. JSON field names are shared with the frontend. */
public record MemeCatalogPayload(int version, String generatedAt, List<MemeCatalogItemPayload> items) {
  public MemeCatalogPayload {
    items = List.copyOf(items);
  }
}

