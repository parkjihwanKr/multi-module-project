package com.memecommerce.commerce.catalog.app.schedule.event;

import com.memecommerce.commerce.catalog.contract.app.CommerceCatalogSaleScheduleApplicationServiceV1;
import com.memecommerce.commerce.catalog.contract.usecase.request.ProcessCommerceCatalogSaleScheduleRequest;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.schedule.event.service.CommerceCatalogSaleScheduleServiceV1;
import com.memecommerce.commerce.catalog.infra.schedule.event.usecase.command.PatchCommerceCatalogSaleStatusCommand;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackStatusCommand;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackStatusCommand;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.usecase.command.PatchProductStatusCommand;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogSaleScheduleApplicationServiceImplV1
    implements CommerceCatalogSaleScheduleApplicationServiceV1 {
  private static final String COMING_SOON = "COMING_SOON";
  private static final String ON_SALE = "ON_SALE";
  private static final String SALE_ENDED = "SALE_ENDED";
  private final CommerceCatalogSaleScheduleServiceV1 service;
  private final Supplier<ProductCommandOutboundPortV1> productCommandOutboundPortSupplier;
  private final Supplier<EmojiCommandOutboundPortV1> emojiCommandOutboundPortSupplier;
  private final Supplier<MemeEmojiCommandOutboundPortV1> memeEmojiCommandOutboundPortSupplier;

  @Override
  public void process(ProcessCommerceCatalogSaleScheduleRequest request) {
    switch (request.getSourceType()) {
      case "PRODUCT" -> processProduct(request);
      case "EMOJI" -> processEmoji(request);
      case "MEME_EMOJI", "MEME-EMOJI" -> processMemeEmoji(request);
      default ->
        throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.UNSUPPORTED_EVENT_TYPE);
    }
  }

  private void processProduct(ProcessCommerceCatalogSaleScheduleRequest request) {
    PatchCommerceCatalogSaleStatusCommand catalogCommand =
        PatchCommerceCatalogSaleStatusCommand.of(request.getSourceType(), request.getSourceId());

    switch (request.getAction()) {
      case "START" ->
        productCommandOutboundPortSupplier.get().patchOnSaleStatus(
            PatchProductStatusCommand.of(request.getSourceId(), COMING_SOON, ON_SALE));
      case "END" ->
        productCommandOutboundPortSupplier.get().patchSaleEndedStatus(
            PatchProductStatusCommand.of(request.getSourceId(), ON_SALE, SALE_ENDED));
      case "DELETE" -> { }
      default -> throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.UNSUPPORTED_EVENT_TYPE);
    }
    patchCatalogStatus(request.getAction(), catalogCommand);
    if ("START".equals(request.getAction())) {
      productCommandOutboundPortSupplier.get().synchronizeStockStatus(request.getSourceId());
    }
  }

  private void processEmoji(ProcessCommerceCatalogSaleScheduleRequest request) {
    PatchCommerceCatalogSaleStatusCommand catalogCommand =
        PatchCommerceCatalogSaleStatusCommand.of(request.getSourceType(), request.getSourceId());

    switch (request.getAction()) {
      case "START" ->
        emojiCommandOutboundPortSupplier.get().patchScheduledOnSaleStatus(
            PatchEmojiPackStatusCommand.of(request.getSourceId(), COMING_SOON, ON_SALE));
      case "END" ->
        emojiCommandOutboundPortSupplier.get().patchSaleEndedStatus(
            PatchEmojiPackStatusCommand.of(request.getSourceId(), ON_SALE, SALE_ENDED));
      case "DELETE" -> { }
      default -> throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.UNSUPPORTED_EVENT_TYPE);
    }

    patchCatalogStatus(request.getAction(), catalogCommand);
  }

  private void processMemeEmoji(ProcessCommerceCatalogSaleScheduleRequest request) {
    PatchCommerceCatalogSaleStatusCommand catalogCommand =
        PatchCommerceCatalogSaleStatusCommand.of(request.getSourceType(), request.getSourceId());

    switch (request.getAction()) {
      case "START" ->
        memeEmojiCommandOutboundPortSupplier.get().patchOnSaleStatus(
            PatchMemeEmojiPackStatusCommand.of(request.getSourceId(), COMING_SOON, ON_SALE));
      case "END" ->
        memeEmojiCommandOutboundPortSupplier.get().patchSaleEndedStatus(
            PatchMemeEmojiPackStatusCommand.of(request.getSourceId(), ON_SALE, SALE_ENDED));
      case "DELETE" -> { }
      default -> throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.UNSUPPORTED_EVENT_TYPE);
    }

    patchCatalogStatus(request.getAction(), catalogCommand);
  }

  private void patchCatalogStatus(
      String action, PatchCommerceCatalogSaleStatusCommand catalogCommand) {
    switch (action) {
      case "START" -> service.patchOnSaleStatus(catalogCommand);
      case "END" -> service.patchSaleEndedStatus(catalogCommand);
      case "DELETE" -> service.patchDeletedStatus(catalogCommand);
      default -> throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.UNSUPPORTED_EVENT_TYPE);
    }
  }
}
