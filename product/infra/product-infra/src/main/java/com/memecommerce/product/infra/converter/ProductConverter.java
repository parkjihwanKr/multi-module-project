package com.memecommerce.product.infra.converter;

import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductView;
import java.util.List;

public class ProductConverter {
  public static ProductView toProductView(
      String name, String description, Long quantity, Long price){
    return ProductView.builder()
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .build();
  }

  public static List<FileRef> toFileRefList(){
    List<FileRef> refList;
    return null;
  }

  public static FileRef toFileRef(){
    return FileRef.builder().build();
  }
}
