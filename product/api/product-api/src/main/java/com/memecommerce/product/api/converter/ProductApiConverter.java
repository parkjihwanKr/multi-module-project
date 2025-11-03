package com.memecommerce.product.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.query.ProductIndexHint;
import com.memecommerce.product.domain.query.ProductPageQuery;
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

  public static ProductPageQuery toProductPageQuery(
      ProductRequestDto.GetListDto dto, String sub){
    return ProductPageQuery.builder()
        .index(null)                              // Handler는 “정책” 모르면 생략 가능, Service가 보정
        .asc(null)                                // null이면 Service에서 기본값 적용
        .page(
            PageRequest.builder()
                .size(dto.getSize())
                .cursor("BASE64")
                .build())
        .userSub(dto.getMine() ? sub : null)      // mine이면 내 것, 아니면 공개 목록
        .status(null)                             // 필수 도메인 필드
        .createdFrom(null)
        .createdTo(null)
        .build();
  }
}
