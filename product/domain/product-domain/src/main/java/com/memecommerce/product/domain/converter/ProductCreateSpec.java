package com.memecommerce.product.domain.converter;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;

@Getter
public class ProductCreateSpec {
  private String userSub;
  private String name;
  private String description;
  private long quantity;
  private long price;

  @Singular("fileRef")
  List<FileRef> fileRefs;

  @Builder(toBuilder = true)
  private ProductCreateSpec(
      String userSub, String name, String description,
      long quantity, long price, List<FileRef> fileRefs){
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub must not be blank");
    }
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("name must not be blank");
    }
    if (quantity < 0) {
      throw new IllegalArgumentException("quantity must be >= 0");
    }
    if (price < 0) {
      throw new IllegalArgumentException("price must be >= 0");
    }

    this.userSub = userSub;
    this.name = name;
    this.description = (description == null ? "" : description);
    this.quantity = quantity;
    this.price = price;

    this.fileRefs = (fileRefs == null || fileRefs.isEmpty())
        ? List.of()
        : List.copyOf(fileRefs);
  }
}
