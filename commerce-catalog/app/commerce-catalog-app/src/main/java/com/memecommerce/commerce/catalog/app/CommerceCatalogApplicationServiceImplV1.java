package com.memecommerce.commerce.catalog.app;

import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.app.snapshot.CatalogTargetSnapshot;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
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
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;

  @Override
  public PageResult<GetCommerceCatalogSummaryResponse> getSummaryPage(
      GetCommerceCatalogSummaryRequest request){
    CatalogTargetSnapshot catalogTargetSnapshot = selectedTarget(request.getType());
    policies.validateGetSummaryPage(request, catalogTargetSnapshot);
    return null;
  }

  private CatalogTargetSnapshot selectedTarget(String type) {
    return switch (type) {
      case "ALL" -> CatalogTargetSnapshot.ofList(
          type,
          productQueryOutboundPort.getSnapshotsByUpdatedAtIndex(),
          emojiQueryOutboundPort.getSnapshotsByUpdatedAtIndex(),
          memeEmojiQueryOutboundPort.getSnapshotsByUpdatedAtIndex());

      case "GENERAL" -> CatalogTargetSnapshot.ofList(
          type,
          productQueryOutboundPort.getSnapshotsByUpdatedAtIndex(),
          null,
          null);

      case "MEME-EMOJI" -> CatalogTargetSnapshot.ofList(
          type,
          null,
          null,
          memeEmojiQueryOutboundPort.getSnapshotsByUpdatedAtIndex());

      case "EMOJI" -> CatalogTargetSnapshot.ofList(
          type,
          null,
          emojiQueryOutboundPort.getSnapshotsByUpdatedAtIndex(),
          null);

      default -> throw new IllegalArgumentException("불가능한 타입 요청입니다.");
    };
  }
}
