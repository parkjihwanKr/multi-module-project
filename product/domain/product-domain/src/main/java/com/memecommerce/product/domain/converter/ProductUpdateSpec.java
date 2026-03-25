package com.memecommerce.product.domain.converter;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ProductUpdateSpec {
  private final String id;
  private final String userSub;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final Boolean isCertVisibility;
  private final List<String> certificateKeyList;

  @Builder(toBuilder = true)
  private ProductUpdateSpec(
      String id, String userSub, String name, String description,
      BigDecimal price, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList, Boolean isCertVisibility){
    // update이기에 null 허용
    if(id == null || id.isBlank())
      throw new IllegalArgumentException("id must not be blank");
    if (userSub.isBlank())
      throw new IllegalArgumentException("userSub must not be blank");
    if (name.isBlank())
      throw new IllegalArgumentException("name must not be blank");
    if (coverImageKey == null || coverImageKey.isBlank())
      throw new IllegalArgumentException("coverImageKey must not be blank");
    if (price.longValue() < 0)
      throw new IllegalArgumentException("price must be >= 0");

    this.id = id;
    this.userSub = userSub;
    this.name = name;
    this.description = (description == null ? "" : description);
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
  }
}
