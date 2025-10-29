package com.memecommerce.product.api.infra.converter;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.product.api.domain.entity.Product.FileRef;
import com.memecommerce.product.api.domain.entity.ProductView;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * API/INFRA 경계에서 사용하는 변환기
 */
public final class ProductConverter {

  private ProductConverter() { }

  public static ProductView toProductView(
      String name, String description, Long quantity, Long price) {
    return ProductView.builder()
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .build();
  }

  public static List<FileRef> toFileRefList(
      List<StoredFileRef> storedFileRefs, String userSub, String type) {
    if (storedFileRefs == null || storedFileRefs.isEmpty()) return List.of();
    return storedFileRefs.stream()
        .filter(Objects::nonNull)
        .map(StoredFileRef::getFileId)
        .filter(Objects::nonNull)
        .map(fileId -> toFileRef(userSub, fileId, type))
        .collect(Collectors.toList()); // (JDK 16+면 .toList() 사용 가능)
  }

  public static List<FileRef> toFileRefs(
      String userSub, List<String> fileIds, String type) {
    if (fileIds == null || fileIds.isEmpty()) return List.of();
    return fileIds.stream()
        .filter(Objects::nonNull)
        .map(fileId -> toFileRef(userSub, fileId, type)) // 단수 변환 호출
        .collect(Collectors.toList());
  }

  public static FileRef toFileRef(String userSub, String fileId, String type) {
    return FileRef.builder()
        .filePk(userSub)
        .fileSk(fileId)
        .type(type)
        .build();
  }
}
