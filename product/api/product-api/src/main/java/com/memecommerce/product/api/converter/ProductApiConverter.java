package com.memecommerce.product.api.converter;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.product.api.dto.ProductRequestDto.CreateDto;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductView;
import java.util.List;

public class ProductApiConverter {
  public static Product toDomain(CreateDto dto, String userSub) {
    return Product.builder()
        .userSub(userSub)
        .name(dto.getName())
        .description(dto.getDescription())
        .quantity(dto.getQuantity())
        .price(dto.getPrice())
        .build();
  }

  public static ProductView toView(
      String name, String description, Long quantity, Long price){
    return ProductView.builder()
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .build();
  }

  public static List<FileRef> toFileRefList(
      List<StoredFileRef> storedFileRefs, String userSub, String type){
    return storedFileRefs.stream().map(
        storedFileRef -> toFileRef(
            storedFileRef.getFileId(), userSub, type)).toList();
  }

  public static FileRef toFileRef(
      String fileId, String userSub, String type){
    return FileRef.builder()
        .filePk(userSub)
        .fileSk(fileId)
        .type(type)
        .build();
  }

  /*  private String userSub;
  private String name;
  private String description;
  private long quantity;
  private long price;

  @Singular("fileRef")
  List<FileRef> fileRefs;*/
  public static ProductCreateSpec toCreateSpec(
      String userSub, String name, String description,
      long quantity, long price, List<FileRef> fileRefs){
    return ProductCreateSpec.builder()
        .userSub(userSub)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .fileRefs(fileRefs)
        .build();
  }
}
