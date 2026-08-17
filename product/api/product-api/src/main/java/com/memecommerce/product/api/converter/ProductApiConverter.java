package com.memecommerce.product.api.converter;

import com.memecommerce.product.api.dto.ProductRequestDto.CreateDraftDto;
import com.memecommerce.product.api.dto.ProductRequestDto.PatchOneDto;
import com.memecommerce.product.api.dto.ProductRequestDto.PatchTagsDto;
import com.memecommerce.product.api.support.ProductApiParser;
import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.contract.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import java.util.List;

public final class ProductApiConverter {
  private ProductApiConverter() {}

  public static CreateProductDraftRequest toCreateRequest(CreateDraftDto dto, String userSub) {
    return CreateProductDraftRequest.of(
        dto.getProductId(),
        userSub,
        dto.getName(),
        dto.getDescription(),
        dto.getQuantity(),
        ProductApiParser.requirePositivePrice(dto.getPrice()),
        dto.getCategory(),
        dto.getColor(),
        dto.getSize(),
        dto.getCoverImageKey(),
        dto.getThumbnailProductImageKey(),
        dto.getImageKeyList(),
        dto.getCertificateKeyList(),
        dto.getCertificates(),
        dto.getImages(),
        toImageDimensions(dto.getImageDimensions()),
        dto.getProductTags(),
        dto.isCertificateVisible(),
        dto.isSearchable(),
        dto.getSaleStartAt(),
        dto.getSaleEndAt());
  }

  private static List<CreateProductDraftRequest.ImageDimension> toImageDimensions(
      List<com.memecommerce.product.api.dto.ProductRequestDto.ImageDimensionDto> dimensions) {
    if (dimensions == null) {
      return List.of();
    }
    return dimensions.stream()
        .map(dimension -> new CreateProductDraftRequest.ImageDimension(
            dimension.getKey(),
            dimension.getWidth() == null ? null : dimension.getWidth().longValue(),
            dimension.getHeight() == null ? null : dimension.getHeight().longValue()))
        .toList();
  }

  public static ApproveRejectProductRequest toApproveRejectRequest(
      String sub, String id, boolean flags) {
    return ApproveRejectProductRequest.of(sub, id, flags);
  }

  public static DeleteProductRequest toDeleteRequest(
      String productId,
      String userSub,
      boolean flags) {
    return DeleteProductRequest.of(productId, userSub, flags);
  }

  public static PatchProductRequest toPatchRequest(
      PatchOneDto dto, String productId, String userSub) {
    return PatchProductRequest.of(
        productId,
        userSub,
        dto.getName(),
        dto.getDescription(),
        dto.getQuantity(),
        ProductApiParser.optionalPositivePrice(dto.getPrice()),
        dto.getCategory(),
        dto.getColor(),
        dto.getSize(),
        dto.getCoverImageKey(),
        dto.getThumbnailProductImageKey(),
        dto.getImageKeyList(),
        dto.getCertificateKeyList(),
        dto.getCertificates(),
        dto.getImages(),
        dto.getIsCertVisibility(),
        dto.getProductTags(),
        dto.getSearchable(),
        dto.getSaleStartAt(),
        dto.getSaleEndAt());
  }

  public static PatchProductTagsRequest toPatchTagsRequest(
      String id, String sub, String role, PatchTagsDto dto){
    return PatchProductTagsRequest.of(
        id, sub, role, dto.getProductTags());
  }

  public static GetProductDetailsRequest toGetDetailsRequest(
      String sub, String id) {
    return GetProductDetailsRequest.of(sub, id);
  }
}
