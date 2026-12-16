package com.memecommerce.product.app.crud;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import com.memecommerce.product.app.crud.cleanup.ProductFileCleanupCoordinator;
import com.memecommerce.product.app.crud.cleanup.ProductFileWork;
import com.memecommerce.product.app.crud.policy.UpdateProductPolicyImplV1;
import com.memecommerce.product.contract.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductEventTypes;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.contract.usecase.response.PatchProductResponse;
import com.memecommerce.product.contract.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.port.crud.service.ProductCrudServiceV1;
import com.memecommerce.product.port.crud.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.crud.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchProductApplicationServiceImplV1 implements PatchProductApplicationServiceV1 {

  private final ProductCrudServiceV1 crudService;
  private final UpdateProductPolicyImplV1 policy;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final ProductFileCleanupCoordinator fileCleanupCoordinator;

  // NOT ALLOWED PRODUCT_STATUS = REVIEW_PENDING
  @Override
  public PatchProductResponse patch(PatchProductRequest request) {
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    Product before = crudService.existAndValidById(request.getId(), user.getSub());
    InventorySnapshot beforeInventory =
        inventoryQueryOutboundPort.getSummary(before.getId(), before.getInventoryIds());
    boolean variantStock = !before.getInventoryIds().isEmpty();
    if (variantStock
        && (!Objects.equals(
                request.getColor(), before.getColor().stream().map(ProductColor::getCode).toList())
            || !Objects.equals(
                request.getSize(), before.getSize().stream().map(ProductSize::getCode).toList())
            || (request.getQuantity() != null
                && !Objects.equals(request.getQuantity(), beforeInventory.getTotalQty()))))
      throw ProductCustomException.invalidArgument("옵션 상품의 색상·사이즈 및 재고는 옵션별로 수정해야 합니다.");
    boolean saleWindowOnlyUpdate = isSaleWindowOnlyUpdate(request, before, beforeInventory);
    policy.validate(request, user, before, saleWindowOnlyUpdate);
    String name = request.getName() == null ? before.getName() : request.getName();

    ProductFileWork fileWork = null;

    try {
      fileWork = fileCleanupCoordinator.replaceFilesIfChanged(request, user);

      ProductStatus targetStatus =
          saleWindowOnlyUpdate
              ? statusForSaleWindow(request.getSaleStartAt(), request.getSaleEndAt(), Instant.now())
              : ProductStatus.REVIEW_PENDING;
      PatchTxnResult updated =
          crudService.patch(
              PatchTxnCommand.of(
                  request.getId(),
                  request.getUserSub(),
                  name,
                  before.getOwnerNickname(),
                  request.getDescription(),
                  before.getStatus(),
                  variantStock ? null : request.getQuantity(),
                  request.getPrice(),
                  request.getCategory(),
                  request.getColor(),
                  request.getSize(),
                  request.getCoverImageKey(),
                  request.getThumbnailProductImageKey(),
                  request.getImageKeyList(),
                  request.getCertificateKeyList(),
                  request.getCertVisibility(),
                  request.getTags(),
                  before.getName(),
                  before.getCreatedAt(),
                  before.getVer(),
                  request.getSaleStartAt(),
                  request.getSaleEndAt(),
                  saleWindowOnlyUpdate ? UUID.randomUUID().toString() : null,
                  saleWindowOnlyUpdate ? ProductEventTypes.PRODUCT_SALE_WINDOW_UPDATED : null,
                  targetStatus,
                  UUID.randomUUID().toString(),
                  "UPDATED",
                  ProductCatalogPayloadJson.of(
                      request.getId(),
                      name,
                      request.getDescription(),
                      request.getPrice(),
                      ProductCategory.from(request.getCategory()),
                      ProductColor.fromCodes(request.getColor()),
                      ProductSize.fromCodes(request.getSize()),
                      request.getCertificateKeyList(),
                      Boolean.TRUE.equals(request.getCertVisibility()),
                      request.getUserSub(),
                      before.getOwnerNickname(),
                      request.getThumbnailProductImageKey(),
                      request.getImageKeyList(),
                      CatalogTag.listOf(request.getTags()),
                      targetStatus,
                      before.getCreatedAt(),
                      request.getSaleStartAt(),
                      request.getSaleEndAt())));

      InventorySnapshot inventorySnapshot =
          inventoryQueryOutboundPort.getSummary(updated.getId(), before.getInventoryIds());

      return PatchProductResponse.of(
          updated.getId(),
          updated.getName(),
          updated.getDescription(),
          updated.getPrice().toPlainString(),
          updated.getCategory().getCode(),
          updated.getColor().stream().map(value -> value.getCode()).toList(),
          updated.getSize().stream().map(value -> value.getCode()).toList(),
          updated.getOwnerNickname(),
          updated.getCreatedAt(),
          updated.getUpdatedAt(),
          updated.getCertificateKeyList(),
          updated.getImageKeyList(),
          updated.getTags().stream().map(tag -> tag.getCode()).toList(),
          updated.getCoverImageKey(),
          updated.getThumbnailProductImageKey(),
          updated.getImageKeyList(),
          updated.isCertVisibility(),
          inventorySnapshot.getAvailableQty(),
          inventorySnapshot.getTotalQty());
    } catch (RuntimeException e) {
      fileCleanupCoordinator.enqueueCleanupQuietly(fileWork);
      throw e;
    }
  }

  private static boolean isSaleWindowOnlyUpdate(
      PatchProductRequest request, Product before, InventorySnapshot inventory) {
    return !Objects.equals(request.getSaleStartAt(), before.getSaleStartAt())
            || !Objects.equals(request.getSaleEndAt(), before.getSaleEndAt())
        ? Objects.equals(request.getName(), before.getName())
            && Objects.equals(request.getDescription(), before.getDescription())
            && Objects.equals(request.getPrice(), before.getPrice())
            && Objects.equals(request.getCategory(), before.getCategory().getCode())
            && Objects.equals(
                request.getColor(),
                before.getColor().stream().map(value -> value.getCode()).toList())
            && Objects.equals(
                request.getSize(), before.getSize().stream().map(value -> value.getCode()).toList())
            && Objects.equals(request.getCoverImageKey(), before.getCoverImageKey())
            && Objects.equals(
                request.getThumbnailProductImageKey(), before.getThumbnailProductImageKey())
            && Objects.equals(request.getImageKeyList(), before.getImageKeyList())
            && Objects.equals(request.getCertificateKeyList(), before.getCertificateKeyList())
            && Objects.equals(request.getTags(), tagCodes(before))
            && Objects.equals(request.getCertVisibility(), before.isCertVisibility())
            && Objects.equals(request.getQuantity(), inventory.getTotalQty())
        : false;
  }

  private static List<String> tagCodes(Product product) {
    return product.getTags().stream().map(tag -> tag.getCode()).toList();
  }

  private static ProductStatus statusForSaleWindow(
      Instant saleStartAt, Instant saleEndAt, Instant now) {
    if (!now.isBefore(saleEndAt)) return ProductStatus.SALE_ENDED;
    return now.isBefore(saleStartAt) ? ProductStatus.ACTIVE : ProductStatus.ON_SALE;
  }

  @Override
  public PatchProductTagsResponse patchTags(PatchProductTagsRequest request) {
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    Product before = crudService.existAndValidById(request.getId(), user.getSub());
    policy.validateTags(request, user, before);

    PatchTagTxnResult afterResult =
        crudService.patchTag(
            PatchProductTagsTxnCommand.of(
                before.getId(),
                request.getProductTags(),
                before.getVer(),
                UUID.randomUUID().toString(),
                ProductCatalogPayloadJson.of(
                    before.getId(),
                    before.getName(),
                    before.getDescription(),
                    before.getPrice(),
                    before.getCategory(),
                    before.getColor(),
                    before.getSize(),
                    before.getCertificateKeyList(),
                    before.isCertVisibility(),
                    before.getUserSub(),
                    before.getOwnerNickname(),
                    before.getThumbnailProductImageKey(),
                    before.getImageKeyList(),
                    com.memecommerce.common.domain.catalog.CatalogTag.listOf(
                        request.getProductTags()),
                    before.getStatus(),
                    before.getCreatedAt(),
                    before.getSaleStartAt(),
                    before.getSaleEndAt())));

    return PatchProductTagsResponse.of(
        afterResult.getId(),
        afterResult.getTags().stream().map(String::valueOf).toList(),
        afterResult.getUpdatedAt());
  }
}
