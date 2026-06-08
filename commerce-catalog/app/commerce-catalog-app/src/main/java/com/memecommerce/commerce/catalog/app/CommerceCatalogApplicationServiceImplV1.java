package com.memecommerce.commerce.catalog.app;

import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.query.GetEmojiItemSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.GetEmojiItemSummaryResponse;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogApplicationServiceImplV1 implements
    CommerceCatalogApplicationServiceV1 {

  private final CatalogPolicies policies;
  private final CommerceCatalogQueryServiceV1 queryService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;

  @Override
  public PageResult<GetCommerceCatalogSummaryResponse> getSummaryPage(
      GetCommerceCatalogSummaryRequest request){
    policies.validateGetSummaryPage(request);

    PageResult<CommerceCatalog> commerceCatalogPage
        = queryService.getSummaryPage(GetCommerceCatalogSummaryQuery.from(request));

    return GetCommerceCatalogSummaryResponse.listOf(commerceCatalogPage);
  }

  @Override
  public PageResult<GetEmojiItemSummaryResponse> getEmojiItemSummaryPage(
      GetEmojiItemSummaryRequest request){
    policies.validateGetEmojiItemSummaryPage(request);

    PageResult<CommerceCatalog> commerceCatalogPage
        = queryService.getEmojiItemSummaryPage(
            GetEmojiItemSummaryQuery.from(request, CommerceCatalogType.EMOJI_ITEM));

    return GetEmojiItemSummaryResponse.listOf(commerceCatalogPage);
  }
}
