package com.memecommerce.product.api.converter;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product.FileRef;
import java.util.List;

public class ProductApiConverter {

  public static List<FileRef> toFileRefList(
      List<StoredFileRef> storedFileRefs, String userSub, String type){
    return storedFileRefs.stream().map(
        storedFileRef -> toFileRef(
            storedFileRef.getFileId(), userSub, type)).toList();
  }

  public static FileRef toFileRef(
      String fileId, String userSub, String type){
    return FileRef.Builder.builder()
        .filePk(userSub)
        .fileSk(fileId)
        .type(type)
        .build();
  }

  public static ProductCreateSpec toCreateSpec(
      String userSub, String ownerNickname, String name, String description,
      long quantity, String coverImageKey, List<String> imageKeyList,
      List<String> certificateKeyList, long price, List<FileRef> fileRefs){
    return ProductCreateSpec.builder()
        .userSub(userSub)
        .ownerNickname(ownerNickname)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .fileRefs(fileRefs)
        .build();
  }

  public static ProductUpdateSpec toUpdateSpec(
      String userSub, String name, String description,
      long quantity, String coverImageKey, List<String> imageKeyList,
      List<String> certificateKeyList, long price, List<FileRef> fileRefs){
    return ProductUpdateSpec.builder()
        .userSub(userSub)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .fileRefs(fileRefs)
        .build();
  }
}
