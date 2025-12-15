package com.memecommerce.product.domain.converter;

import com.memecommerce.product.domain.entity.Product.FileRef;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;

@Getter
public class ProductCreateSpec {
  private String userSub;
  private String ownerNickname;
  private String name;
  private String description;
  private Long quantity;
  private BigDecimal price;
  private String coverImageKey;
  private List<String> imageKeyList;
  private List<String> certificateKeyList;
  @Singular("fileRef")
  List<FileRef> fileRefs;

  @Builder(toBuilder = true)
  private ProductCreateSpec(
      String userSub, String ownerNickname, String name, String description,
      long quantity, BigDecimal price, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList,
      List<FileRef> fileRefs){
    if (ownerNickname == null || ownerNickname.isBlank())
      throw new IllegalArgumentException("ownerNickname must not be blank");
    if (userSub == null || userSub.isBlank())
      throw new IllegalArgumentException("userSub must not be blank");
    if (name == null || name.isBlank())
      throw new IllegalArgumentException("name must not be blank");
    if (coverImageKey == null || coverImageKey.isBlank())
      throw new IllegalArgumentException("coverImageKey must not be blank");
    if (quantity < 0)
      throw new IllegalArgumentException("quantity must be >= 0");
    if (price.longValue() < 0)
      throw new IllegalArgumentException("price must be >= 0");

    this.userSub = userSub;
    this.ownerNickname = ownerNickname;
    this.name = name;
    this.description = (description == null ? "" : description);
    this.quantity = quantity;
    this.price = price;
    this.coverImageKey = coverImageKey;

    this.imageKeyList = (imageKeyList == null || imageKeyList.isEmpty())
        ? List.of()
        : List.copyOf(imageKeyList);
    this.certificateKeyList
        = (certificateKeyList == null || certificateKeyList.isEmpty())
        ? List.of()
        : List.copyOf(certificateKeyList);
    this.fileRefs = (fileRefs == null || fileRefs.isEmpty())
        ? List.of()
        : List.copyOf(fileRefs);
  }
}
