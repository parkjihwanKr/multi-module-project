package com.memecommerce.product.api.converter;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.api.dto.ProductRequestDto.CreateDraftDto;
import com.memecommerce.product.api.dto.ProductRequestDto.UpdateOneDto;
import com.memecommerce.product.api.view.ProductPageView;
import com.memecommerce.product.api.view.ProductPageView.ItemView;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.RegisterHotDealProductRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import java.util.ArrayList;
import java.util.List;

public final class ProductApiConverter {
  private ProductApiConverter() {}

  public static CreateProductDraftRequest toCreateRequest(CreateDraftDto dto, String userSub) {
    return CreateProductDraftRequest.builder()
        .userSub(userSub)
        .name(dto.getName())
        .description(dto.getDescription())
        .quantity(dto.getQuantity())
        .price(dto.getPrice())
        .categories(ProductCategory.from(dto.getCategories()))
        .coverImageKey(dto.getCoverImageKey())
        .imageKeyList(dto.getImageKeyList())
        .certificateKeyList(dto.getCertificateKeyList())
        .images(dto.getImages())
        .certificates(dto.getCertificates())
        .build();
  }

  public static ApproveRejectProductRequest toApproveRejectRequest(
      String sub, String id, boolean flags) {
    return ApproveRejectProductRequest.of(sub, id, flags);
  }

  public static DeleteProductRequest toDeleteRequest(String productId, String userSub, boolean flags) {
    return DeleteProductRequest.of(productId, userSub, flags);
  }

  public static UpdateProductRequest toUpdateCommand(
      UpdateOneDto dto, String productId, String userSub) {
    return UpdateProductRequest.builder()
        .id(productId)
        .userSub(userSub)
        .name(dto.getName())
        .description(dto.getDescription())
        .quantity(dto.getQuantity())
        .price(dto.getPrice())
        .categories(ProductCategory.from(dto.getCategories()))
        .coverImageKey(dto.getCoverImageKey())
        .imageKeyList(dto.getImageKeyList())
        .certificateKeyList(dto.getCertificateKeyList())
        .images(dto.getImages())
        .certificates(dto.getCertificates())
        .certVisibility(dto.getIsCertVisibility())
        .build();
  }

  public static ProductPageView.PageView toPageView(PageResult<GetSummarizedProductResult> page) {
    List<ItemView> items = new ArrayList<>();
    List<GetSummarizedProductResult> list = page.getItems();

    if (list != null) {
      for (GetSummarizedProductResult product : list) {
        items.add(toItemView(product));
      }
    }

    return ProductPageView.PageView.from(page.isHasMore(), page.getNextCursor(), items);
  }

  public static ItemView toItemView(GetSummarizedProductResult product) {
    String createdAt = product.getCreatedAt() == null ? null : product.getCreatedAt().toString();

    return ItemView.builder()
        .id(safeStr(product.getId()))
        .name(safeStr(product.getName()))
        .price(product.getPrice())
        .description(safeStr(product.getDescription()))
        .createdAt(createdAt)
        .coverImageKey(null)
        .build();
  }

  public static ProductView toAvailNameView(String name, boolean isAvail) {
    return ProductView.builder().name(name).isAvailName(isAvail).build();
  }

  public static ProductView toView(GetProductResult productResult) {
    return ProductView.builder()
        .id(productResult.getId())
        .name(productResult.getName())
        .description(productResult.getDescription())
        .ownerNickname(productResult.getOwnerNickname())
        .price(productResult.getPrice())
        .status(productResult.getStatus())
        .categories(
            productResult.getCategories() == null ? null : productResult.getCategories().getCode())
        .coverImageKey(productResult.getCoverImageKey())
        .imageKeyList(productResult.getImageKeyList())
        .certVisibility(productResult.isCertVisibility())
        .build();
  }

  public static ProductView toView(UpdateProductResult productResult) {
    return ProductView.builder()
        .id(productResult.getId())
        .name(productResult.getName())
        .description(productResult.getDescription())
        .ownerNickname(productResult.getOwnerNickname())
        .price(productResult.getPrice())
        .categories(
            productResult.getCategories() == null ? null : productResult.getCategories().getCode())
        .coverImageKey(productResult.getCoverImageKey())
        .imageKeyList(productResult.getImageKeyList())
        .certVisibility(productResult.isCertVisibility())
        .createdAt(productResult.getCreatedAt() == null ? null : productResult.getCreatedAt().toEpochMilli())
        .build();
  }

  public static RegisterHotDealProductRequest toRegisterHotDealRequest(
      String sub, String id, ProductRequestDto.CreateHotDealDto dto){
    return RegisterHotDealProductRequest.of(sub, id, dto.getHotDealStartAt(), dto.getHotDealEndAt());
  }

  private static String safeStr(Object value) {
    return value == null ? null : value.toString();
  }
}
