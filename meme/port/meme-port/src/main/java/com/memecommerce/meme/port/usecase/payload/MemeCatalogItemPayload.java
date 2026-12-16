package com.memecommerce.meme.port.usecase.payload;

public record MemeCatalogItemPayload(
    String id, String name, String description, Boolean allowDerivative, Boolean allowCommercialUse) {}

