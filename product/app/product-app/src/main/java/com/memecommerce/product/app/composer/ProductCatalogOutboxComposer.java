package com.memecommerce.product.app.composer;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCatalogOutboxComposer {

  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  public ProductCatalogOutboxDraft forCreateDraft(
      String productId,
      CreateProductDraftRequest request,
      UserIdentitySnapshot user,
      ProductStatus status,
      long searchBoostScore,
      Instant now
  ) {
    SerializeProductCatalogCommand command =
        SerializeProductCatalogCommand.of(
            productId,
            request.getName(),
            request.getDescription(),
            request.getPrice().toPlainString(),
            request.getColor() == null ? null : request.getColor().getCode(),
            request.getSize() == null ? null : request.getSize().getCode(),
            user.getSub(),
            user.getNickname(),
            request.getCoverImageKey(),
            toCodes(request.getTags()),
            request.isSearchable(),
            searchBoostScore,
            status.getCode(),
            UseCaseSupport.isoInstant(now),
            UseCaseSupport.isoInstant(request.getSaleStartAt()),
            UseCaseSupport.isoInstant(request.getSaleEndAt()));

    return draft(command);
  }

  public ProductCatalogOutboxDraft forPatch(Product before, PatchProductRequest request) {
    SerializeProductCatalogCommand command =
        SerializeProductCatalogCommand.of(
            before.getId(),
            request.getName(),
            request.getDescription(),
            request.getPrice().toPlainString(),
            request.getColor().getCode(),
            request.getSize().getCode(),
            before.getUserSub(),
            before.getOwnerNickname(),
            request.getCoverImageKey(),
            toCodes(request.getTags()),
            request.isSearchable(),
            before.getSearchBoostScore(),
            before.getStatus().getCode(),
            UseCaseSupport.isoInstant(before.getCreatedAt()),
            UseCaseSupport.isoInstant(request.getSaleStartAt()),
            UseCaseSupport.isoInstant(request.getSaleEndAt()));

    return draft(command);
  }

  public ProductCatalogOutboxDraft forPatchTags(Product before, List<CatalogTag> tags) {
    SerializeProductCatalogCommand command =
        SerializeProductCatalogCommand.of(
            before.getId(),
            before.getName(),
            before.getDescription(),
            before.getPrice().toPlainString(),
            before.getColor().getCode(),
            before.getSize().getCode(),
            before.getUserSub(),
            before.getOwnerNickname(),
            before.getCoverImageKey(),
            toCodes(tags),
            before.isSearchable(),
            before.getSearchBoostScore(),
            before.getStatus().getCode(),
            UseCaseSupport.isoInstant(before.getCreatedAt()),
            UseCaseSupport.isoInstant(before.getSaleStartAt()),
            UseCaseSupport.isoInstant(before.getSaleEndAt()));

    return draft(command);
  }

  public ProductCatalogOutboxDraft forCurrent(Product product) {
    SerializeProductCatalogCommand command =
        SerializeProductCatalogCommand.of(
            product.getId(),
            product.getName(),
            product.getDescription(),
            product.getPrice().toPlainString(),
            product.getColor().getCode(),
            product.getSize().getCode(),
            product.getUserSub(),
            product.getOwnerNickname(),
            product.getCoverImageKey(),
            toCodes(product.getTags()),
            product.isSearchable(),
            product.getSearchBoostScore(),
            product.getStatus().getCode(),
            UseCaseSupport.isoInstant(product.getCreatedAt()),
            UseCaseSupport.isoInstant(product.getSaleStartAt()),
            UseCaseSupport.isoInstant(product.getSaleEndAt()));

    return draft(command);
  }

  public ProductCatalogOutboxDraft forApprove(Product product) {
    return draft(base(product).approve(ProductStatus.ACTIVE.getCode()));
  }

  public ProductCatalogOutboxDraft forReject(Product product) {
    return draft(base(product).reject(ProductStatus.REJECTED.getCode()));
  }

  private SerializeProductCatalogCommand base(Product product) {
    return SerializeProductCatalogCommand.of(
        product.getId(),
        product.getName(),
        product.getDescription(),
        product.getPrice().toPlainString(),
        product.getColor().getCode(),
        product.getSize().getCode(),
        product.getUserSub(),
        product.getOwnerNickname(),
        product.getCoverImageKey(),
        toCodes(product.getTags()),
        product.isSearchable(),
        product.getSearchBoostScore(),
        product.getStatus().getCode(),
        UseCaseSupport.isoInstant(product.getCreatedAt()),
        UseCaseSupport.isoInstant(product.getSaleStartAt()),
        UseCaseSupport.isoInstant(product.getSaleEndAt()));
  }

  private ProductCatalogOutboxDraft draft(SerializeProductCatalogCommand command) {
    return ProductCatalogOutboxDraft.of(
        commerceCatalogOutboxOutboundPort.generateId(),
        commerceCatalogOutboxOutboundPort.serialize(command));
  }

  private static List<String> toCodes(List<CatalogTag> tags) {
    if (tags == null || tags.isEmpty()) {
      return List.of();
    }
    return tags.stream()
        .map(CatalogTag::getCode)
        .toList();
  }
}