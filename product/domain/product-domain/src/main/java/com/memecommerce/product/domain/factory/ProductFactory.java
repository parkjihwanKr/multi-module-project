package com.memecommerce.product.domain.factory;

import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ProductFactory {
  private final Clock clock;

  public ProductFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  public Product from(ProductCreateSpec spec) {
    Instant now = Instant.now(clock);
    List<FileRef> refs = spec.getFileRefs() == null ? List.of() : spec.getFileRefs();
    List<Product.FileRef> images = refs.stream()
        .filter(fr -> "product-images".equalsIgnoreCase(fr.getType()))
        .toList();
    List<Product.FileRef> certs = refs.stream()
        .filter(fr -> "product-certificates".equalsIgnoreCase(fr.getType()))
        .toList();

    return Product.Builder.builder()
        .id(UUID.randomUUID().toString())
        .userSub(spec.getUserSub())
        .name(spec.getName())
        .description(spec.getDescription())
        .price(spec.getPrice())
        .quantity(spec.getQuantity())
        .status("REVIEW_PENDING")
        .coverImageKey(spec.getCoverImageKey())
        .imageKeyList(spec.getImageKeyList())
        .certificateKeyList(spec.getCertificateKeyList())
        .createdAt(now)
        .updatedAt(now)
        .certVisibility(false)
        .imageList(images)
        .certificates(certs)
        .build();
  }
}
