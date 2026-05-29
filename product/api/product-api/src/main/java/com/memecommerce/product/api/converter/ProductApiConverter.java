package com.memecommerce.product.api.converter;

import com.memecommerce.product.api.dto.ProductRequestDto.CreateDraftDto;
import com.memecommerce.product.api.dto.ProductRequestDto.PatchOneDto;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;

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

  public static PatchProductRequest toPatchRequest(
      PatchOneDto dto, String productId, String userSub, String role) {
    return PatchProductRequest.builder()
        .id(productId)
        .userSub(userSub)
        .name(dto.getName())
        .role(role)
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

  public static GetProductDetailsRequest toGetDetailsRequest(
      String sub, String id){
    return GetProductDetailsRequest.of(sub, id);
  }

  public static ProductView toAvailNameView(String name, boolean isAvail) {
    return ProductView.builder().name(name).isAvailName(isAvail).build();
  }
}
