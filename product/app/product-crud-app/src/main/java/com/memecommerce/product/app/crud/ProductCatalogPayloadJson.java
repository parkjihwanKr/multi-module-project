package com.memecommerce.product.app.crud;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

final class ProductCatalogPayloadJson {
  private ProductCatalogPayloadJson() {}

  static String of(
      String id,
      String name,
      String description,
      BigDecimal price,
      ProductCategory category,
      List<ProductColor> color,
      List<ProductSize> size,
      List<String> certificates,
      boolean certVisibility,
      String ownerSub,
      String ownerNickname,
      String thumbnailImageKey,
      List<String> imageKeyList,
      List<CatalogTag> tags,
      ProductStatus status,
      Instant createdAt,
      Instant saleStartAt,
      Instant saleEndAt) {
    return "{"
        + field("id", id)
        + ","
        + field("name", name)
        + ","
        + field("description", description)
        + ","
        + field("price", price.toPlainString())
        + ","
        + field("category", category.getCode())
        + ","
        + array("color", color.stream().map(value -> value.getCode()).toList())
        + ","
        + array("size", size.stream().map(value -> value.getCode()).toList())
        + ","
        + array("certificatesToString", certificates)
        + ","
        + "\"certVisibility\":"
        + certVisibility
        + ","
        + field("ownerSub", ownerSub)
        + ","
        + field("ownerNickname", ownerNickname)
        + ","
        + field("thumbnailImageKey", thumbnailImageKey)
        + ","
        + array("imageKeyList", imageKeyList)
        + ","
        + array("tags", tags.stream().map(CatalogTag::getCode).toList())
        + ","
        + field("status", status.getCode())
        + ","
        + field("createdAt", UseCaseSupport.isoInstant(createdAt))
        + ","
        + field("saleStartAt", UseCaseSupport.isoInstant(saleStartAt))
        + ","
        + field("saleEndAt", UseCaseSupport.isoInstant(saleEndAt))
        + "}";
  }

  private static String field(String name, String value) {
    return "\"" + name + "\":" + value(value);
  }

  private static String array(String name, List<String> values) {
    return "\""
        + name
        + "\":["
        + values.stream().map(ProductCatalogPayloadJson::value).collect(Collectors.joining(","))
        + "]";
  }

  private static String value(String value) {
    return value == null ? "null" : "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }
}
