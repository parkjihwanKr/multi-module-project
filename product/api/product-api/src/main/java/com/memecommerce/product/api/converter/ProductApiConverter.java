package com.memecommerce.product.api.converter;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.api.dto.ProductRequestDto.CreateDto;
import com.memecommerce.product.api.dto.ProductRequestDto.UpdateOneDto;
import com.memecommerce.product.api.view.ProductPageView;
import com.memecommerce.product.api.view.ProductPageView.ItemView;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.port.usecase.request.CreateProductRequest;
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.response.CreateProductResponse;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import java.util.ArrayList;
import java.util.List;

public final class ProductApiConverter {
  private ProductApiConverter(){}

  public static CreateProductRequest toCreateRequest(CreateDto dto, String userSub) {
    return CreateProductRequest.builder()
        .name(dto.getName())
        .description(dto.getDescription())
        .quantity(dto.getQuantity())
        .imageKeyList(dto.getImageKeyList())
        .coverImageKey(dto.getCoverImageKey())
        //.certificates(dto.getCertificates())
        //.images(dto.getCertificates())
        .userSub(userSub)
        .build();
  }

  public static DeleteProductCommand toDeleteCommand(String userSub, String productId) {
    return DeleteProductCommand.builder()
        .id(productId)
        .userSub(userSub)
        .build();
  }

  public static UpdateProductRequest toUpdateCommand(UpdateOneDto dto) {
    return UpdateProductRequest.builder().name(dto.getName()).build();
  }

//  private static final Method GET_COVER_IMAGE_KEY = resolveCoverGetter();

//  private static Method resolveCoverGetter() {
//    try {
//      return Product.class.getMethod("getCoverImageKey");
//    } catch (Exception ignore) {
//      return null;
//    }
//  }

  public static ProductPageView.PageView toPageView(PageResult<GetSummarizedProductResult> page) {
    List<ItemView> items = new ArrayList<>();
    List<GetSummarizedProductResult> list = page.getItems();

    if (list != null) {
      for (GetSummarizedProductResult p : list) {
        items.add(toItemView(p));
      }
    }

    return ProductPageView.PageView.from(
        page.isHasMore(),
        page.getNextCursor(),
        items
    );
  }

  public static ItemView toItemView(GetSummarizedProductResult p) {
    String createdAt = p.getCreatedAt() == null
        ? null
        : p.getCreatedAt().toString();

    String coverImageKey = null;

    return ItemView.builder()
        .id(safeStr(p.getId()))
        .name(safeStr(p.getName()))
        .price(p.getPrice())
        .description(safeStr(p.getDescription()))
        .createdAt(createdAt)
        .coverImageKey(coverImageKey)
        .build();
  }

  public static ProductView toAvailNameView(String name, boolean isAvail) {
    return ProductView.builder()
        .name(name)
        .isAvailName(isAvail)
        .build();
  }

  public static ProductView toView(CreateProductResponse productResult) {
    return ProductView.builder()
        .id(productResult.getId())
        .name(productResult.getName())
        .description(productResult.getDescription())
        .ownerNickname(productResult.getOwnerNickname())
        .price(productResult.getPrice())
        // .status(productResult.getStatus())
        .coverImageKey(productResult.getCoverImageKey())
        .imageKeyList(productResult.getImageKeyList())
        // .createdAt(productResult.getCreatedAt())
        //.certificates(productResult.getCertificatesToString())
        //.imageList(productResult.getImageList())
        .certVisibility(productResult.isCertVisibility())
        .build();
  }

  public static ProductView toView(GetProductResult productResult) {
    return ProductView.builder()
        .id(productResult.getId())
        .name(productResult.getName())
        .description(productResult.getDescription())
        .ownerNickname(productResult.getOwnerNickname())
        .price(productResult.getPrice())
        // .status(productResult.getStatus())
        .coverImageKey(productResult.getCoverImageKey())
        .imageKeyList(productResult.getImageKeyList())
        // .createdAt(productResult.getCreatedAt())
        //.certificates(productResult.getCertificatesToString())
        //.imageList(productResult.getImageList())
        .certVisibility(productResult.isCertVisibility())
        .build();
  }

  public static ProductView toView(UpdateProductResult productResult){
    return ProductView.builder().build();
  }

  private static String safeStr(Object v) {
    return v == null ? null : v.toString();
  }
}
