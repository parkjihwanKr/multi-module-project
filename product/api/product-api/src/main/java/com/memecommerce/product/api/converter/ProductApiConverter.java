package com.memecommerce.product.api.converter;

import com.memecommerce.product.api.dto.ProductRequestDto.CreateDraftDto;
import com.memecommerce.product.api.dto.ProductRequestDto.PatchOneDto;
import com.memecommerce.product.api.dto.ProductRequestDto.PatchTagsDto;
import com.memecommerce.product.api.query.SearchProductQueryParams;
import com.memecommerce.product.api.support.ProductApiParser;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.port.usecase.request.SearchProductsRequest;

public final class ProductApiConverter {
  private ProductApiConverter() {}

  public static CreateProductDraftRequest toCreateRequest(CreateDraftDto dto, String userSub) {
    return CreateProductDraftRequest.of(
        userSub,
        dto.getName(),
        dto.getDescription(),
        dto.getQuantity(),
        ProductApiParser.requirePositivePrice(dto.getPrice()),
        ProductCategory.from(dto.getCategories()),
        dto.getCoverImageKey(),
        dto.getImageKeyList(),
        dto.getCertificateKeyList(),
        dto.getCertificates(),
        dto.getImages(),
        ProductTag.listOf(dto.getProductTags()),
        dto.isSearchable(),
        dto.getSearchBoostScore());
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
      PatchOneDto dto,
      String productId,
      String userSub,
      String role) {
    return PatchProductRequest.of(
        productId,
        userSub,
        role,
        dto.getName(),
        dto.getDescription(),
        dto.getQuantity(),
        ProductApiParser.optionalPositivePrice(dto.getPrice()),
        ProductCategory.from(dto.getCategories()),
        dto.getCoverImageKey(),
        dto.getImageKeyList(),
        dto.getCertificateKeyList(),
        dto.getCertificates(),
        dto.getImages(),
        dto.getIsCertVisibility(),
        ProductTag.listOf(dto.getProductTags()),
        dto.getSearchable(),
        dto.getSearchBoostScore());
  }

  public static PatchProductTagsRequest toPatchTagsRequest(
      String id, String sub, String role, PatchTagsDto dto){
    return PatchProductTagsRequest.of(
        id, sub, role, ProductTag.listOf(dto.getProductTags()));
  }

  public static SearchProductsRequest toSearchRequest(
      SearchProductQueryParams params) {
    return SearchProductsRequest.of(
        params.getTitle(),
        params.getCategory(),
        params.getTags(),
        params.getMinPrice(),
        params.getMaxPrice(),
        params.getSort(),
        params.getLimit(),
        params.getNextToken());
  }

  public static GetProductDetailsRequest toGetDetailsRequest(
      String sub,
      String id) {
    return GetProductDetailsRequest.of(sub, id);
  }
}
