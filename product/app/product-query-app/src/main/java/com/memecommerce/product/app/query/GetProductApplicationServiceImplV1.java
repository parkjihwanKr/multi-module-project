package com.memecommerce.product.app.query;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.app.query.policy.GetProductPolicyV1;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.contract.usecase.response.GetProductResponse;
import com.memecommerce.product.contract.usecase.response.GetProductSummaryResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import com.memecommerce.product.port.query.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.query.usecase.result.GetProductSummaryResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.product.contract.usecase.response.ProductVariantStockResponse;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductApplicationServiceImplV1 implements GetProductApplicationServiceV1 {
  private static final String METRIC_TARGET_TYPE = "PRODUCT";
  private static final String ROLE_ADMIN = "ADMIN";
  private static final String ROLE_SELLER = "SELLER";

  private final ProductQueryServiceV1 queryService;
  private final GetProductPolicyV1 policy;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CommerceMetricCommandOutboundPortV1 commerceMetricCommandOutboundPort;
  private final CommerceMetricQueryOutboundPortV1 commerceMetricQueryOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;

  @Override
  public GetProductResponse getDetails(GetProductDetailsRequest request) {
    Product product = queryService.getById(request.getId());

    if (product.getStatus() == ProductStatus.DELETED
        && !canAccessDeletedProducts(request.getSub())) {
      throw new SecurityException("soft deleted product is not accessible");
    }

    policy.validate(product.getName(), product.getDescription());

    List<ProductVariantStockResponse> variants = getVariantStocks(product);

    boolean isOwner = request.getSub() != null && request.getSub().equals(product.getUserSub());
    if (isOwner) {
      long viewCount =
          commerceMetricQueryOutboundPort.getViewCount(METRIC_TARGET_TYPE, product.getId());
      return GetProductResponse.ofOwner(
          product.getId(),
          product.getName(),
          product.getDescription(),
          decimal(product.getPrice()),
          product.getStatus() == null ? null : product.getStatus().getCode(),
          product.getCategory() == null ? null : product.getCategory().getCode(),
          product.getColor() == null
              ? null
              : product.getColor().stream().map(value -> value.getCode()).toList(),
          product.getSize() == null
              ? null
              : product.getSize().stream().map(value -> value.getCode()).toList(),
          variants,
          product.getOwnerNickname(),
          product.getCreatedAt(),
          product.getTags().stream().map(CatalogTag::getCode).toList(),
          product.getCertificateKeyList(),
          product.getImageKeyList(),
          product.getCoverImageKey(),
          product.getThumbnailProductImageKey(),
          product.isCertVisibility(),
          viewCount);
    }

    long viewCount =
        commerceMetricCommandOutboundPort.incrementViewCount(METRIC_TARGET_TYPE, product.getId());
    return GetProductResponse.ofPublic(
        product.getId(),
        product.getName(),
        product.getDescription(),
        decimal(product.getPrice()),
        product.getStatus() == null ? null : product.getStatus().getCode(),
        product.getCategory() == null ? null : product.getCategory().getCode(),
        product.getColor() == null
            ? null
            : product.getColor().stream().map(value -> value.getCode()).toList(),
        product.getSize() == null
            ? null
            : product.getSize().stream().map(value -> value.getCode()).toList(),
        variants,
        product.getOwnerNickname(),
        product.getCreatedAt(),
        product.getTags().stream().map(CatalogTag::getCode).toList(),
        product.getImageKeyList(),
        product.getCoverImageKey(),
        product.getThumbnailProductImageKey(),
        product.isCertVisibility(),
        viewCount);
  }

  private List<ProductVariantStockResponse> getVariantStocks(Product product) {
    // 1) 저장된 색상·사이즈 조합의 현재 재고를 조회한다.
    if (!product.getInventoryIds().isEmpty()) {
      return product.getInventoryIds().stream().map(inventoryId -> {
        String[] parts = inventoryId.split("#", -1);
        if (parts.length != 3 || !product.getId().equals(parts[0])) {
          throw new IllegalArgumentException("상품 옵션 재고 식별자가 올바르지 않습니다.");
        }
        var stock = inventoryQueryOutboundPort.getById(inventoryId);
        return ProductVariantStockResponse.of(inventoryId, parts[1], parts[2],
            stock.getAvailableQty(), stock.getReservedQty(), stock.getTotalQty());
      }).toList();
    }
    // 2) 단일 옵션의 기존 상품은 상품 ID 재고를 사용한다.
    if (product.getColor().size() == 1 && product.getSize().size() == 1) {
      var stock = inventoryQueryOutboundPort.getById(product.getId());
      return List.of(ProductVariantStockResponse.of(product.getId(),
          product.getColor().get(0).getCode(), product.getSize().get(0).getCode(),
          stock.getAvailableQty(), stock.getReservedQty(), stock.getTotalQty()));
    }
    return List.of();
  }

  @Override
  public PageResult<GetProductSummaryResponse> getSummaryPage(
      GetProductSummaryPageRequest request) {
    policy.validateGetSummarizedProductPage(request);
    validateDeletedSummaryAccess(request);

    GetProductSummaryPageQuery query =
        GetProductSummaryPageQuery.of(
            request.getPageRequest(),
            request.getOwnerSub(),
            request.isMine(),
            request.getIndex(),
            request.getAsc(),
            request.getStatus(),
            request.getName(),
            request.getNamePrefix(),
            request.getPriceFrom(),
            request.getPriceTo(),
            request.getCreatedFrom(),
            request.getCreatedTo(),
            request.getUpdatedFrom(),
            request.getUpdatedTo(),
            request.getCategories(),
            request.getTags());

    PageResult<GetProductSummaryResult> productPageResult = queryService.getSummaryPage(query);

    List<GetProductSummaryResult> visibleProducts =
        filterDeletedProducts(productPageResult.getItems(), request.getOwnerSub());

    return PageResult.of(
        visibleProducts.stream()
            .map(
                result ->
                    GetProductSummaryResponse.of(
                        result.getId(),
                        result.getName(),
                        result.getDescription(),
                        result.getPrice(),
                        result.getCategory() == null ? null : result.getCategory().getCode(),
                        result.getOwnerNickname(),
                        result.getCreatedAt(),
                        result.getCertificateKeyList(),
                        result.getImageKeyList(),
                        result.getCoverImageKey(),
                        result.getThumbnailProductImageKey(),
                        result.isCertVisibility()))
            .toList(),
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }

  @Override
  public void checkDuplicateName(String name) {
    queryService.assertNameNotDuplicated(name);
  }

  private static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }

  public void validateDeletedSummaryAccess(GetProductSummaryPageRequest request) {
    if (request == null) {
      return;
    }
    if (request.getStatus() == null
        || !ProductStatus.DELETED.getCode().equalsIgnoreCase(request.getStatus())) {
      return;
    }
    if (!canAccessDeletedProducts(request.getOwnerSub())) {
      throw new SecurityException("soft deleted products are not accessible for this role");
    }
  }

  public boolean canAccessDeletedProducts(String sub) {
    UserIdentitySnapshot identity = getIdentitySnapshot(sub);
    if (identity == null || identity.getRole() == null) {
      return false;
    }

    String role = identity.getRole();
    return ROLE_ADMIN.equals(role) || ROLE_SELLER.equals(role);
  }

  public List<GetProductSummaryResult> filterDeletedProducts(
      List<GetProductSummaryResult> products, String sub) {
    if (products == null || products.isEmpty()) return products;
    boolean containsDeletedProduct =
        products.stream().anyMatch(product -> product.getStatus() == ProductStatus.DELETED);
    if (!containsDeletedProduct || canAccessDeletedProducts(sub)) return products;

    return products.stream()
        .filter(product -> product.getStatus() != ProductStatus.DELETED)
        .toList();
  }

  private UserIdentitySnapshot getIdentitySnapshot(String sub) {
    if (sub == null || sub.isBlank()) return null;
    return userQueryOutboundPort.getIdentitySnapshot(sub);
  }
}
