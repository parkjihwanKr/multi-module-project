package com.memecommerce.product.domain.converter;

import com.memecommerce.product.domain.entity.Product.FileRef;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;

@Getter
public class ProductUpdateSpec {
  private String id;
  private String userSub;
  private String name;
  private String description;
  private Long quantity;
  private BigDecimal price;
  private String coverImageKey;
  private List<String> imageKeyList;
  private Boolean isCertVisibility;
  private List<String> certificateKeyList;
  @Singular("fileRef")
  List<FileRef> fileRefs;

  @Builder(toBuilder = true)
  private ProductUpdateSpec(
      String id, String userSub, String name, String description,
      long quantity, BigDecimal price, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList,
      List<FileRef> fileRefs, Boolean isCertVisibility){
    // update이기에 null 허용
    if(id == null || id.isBlank())
      throw new IllegalArgumentException("id must not be blank");
    if (userSub.isBlank())
      throw new IllegalArgumentException("userSub must not be blank");
    if (name.isBlank())
      throw new IllegalArgumentException("name must not be blank");
    if (coverImageKey == null || coverImageKey.isBlank())
      throw new IllegalArgumentException("coverImageKey must not be blank");
    if (quantity < 0)
      throw new IllegalArgumentException("quantity must be >= 0");
    if (price.longValue() < 0)
      throw new IllegalArgumentException("price must be >= 0");

    this.id = id;
    this.userSub = userSub;
    this.name = name;
    this.description = (description == null ? "" : description);
    this.quantity = quantity;
    this.price = price;
    this.coverImageKey = coverImageKey;
    this.isCertVisibility = isCertVisibility;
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
