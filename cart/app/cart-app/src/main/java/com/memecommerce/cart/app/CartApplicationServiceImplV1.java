package com.memecommerce.cart.app;

import com.memecommerce.cart.app.policy.CartPolicies;
import com.memecommerce.cart.app.support.CartTargetSnapshot;
import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.service.CartCommandServiceV1;
import com.memecommerce.cart.port.service.CartQueryServiceV1;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.GetCartSummaryPageRequest;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import com.memecommerce.cart.port.usecase.request.PatchCartItemQuantityRequest;
import com.memecommerce.cart.port.usecase.response.CreateCartItemResponse;
import com.memecommerce.cart.port.usecase.response.GetCartSummaryPageResponse;
import com.memecommerce.cart.port.usecase.response.PatchCartItemQuantityResponse;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CartApplicationServiceImplV1 implements CartApplicationServiceV1 {

  private final CartPolicies policies;
  private final CartQueryServiceV1 queryService;
  private final CartCommandServiceV1 commandService;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;

  @Override
  public CreateCartItemResponse createItem(CreateCartItemRequest request) {
    // 1) 사용자 식별 스냅샷 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 장바구니에 담을 대상 유형에 맞는 스냅샷 조회
    CartTargetSnapshot targetSnapshot;
    if (request.getItemType().isProduct()) {
      targetSnapshot = CartTargetSnapshot.productOf(
          productQueryOutboundPort.findOnSaleSnapshotById(request.getItemId()));
    } else if (request.getItemType().isEmoji()) {
      targetSnapshot = CartTargetSnapshot.emojiOf(
          emojiQueryOutboundPort.getSnapshotById(request.getItemId()));
    } else {
      targetSnapshot = CartTargetSnapshot.memeEmojiOf(
          memeEmojiQueryOutboundPort.getSnapshotById(request.getItemId()));
    }

    // 3) 장바구니 항목 생성 정책 검증
    policies.validateCreate(request, userIdentitySnapshot, targetSnapshot);

    // 4) 장바구니 항목 생성
    Cart cart = commandService.create(
        CreateCartCommand.of(
            userIdentitySnapshot.getSub(),
            request.getItemType(),
            request.getItemId(),
            targetSnapshot.getTitle(),
            targetSnapshot.getThumbnailImageKey(),
            targetSnapshot.getUnitPrice(),
            request.getQuantity()));

    // 5) 생성된 장바구니 항목 응답 변환
    return CreateCartItemResponse.from(cart);
  }

  @Override
  public PageResult<GetCartSummaryPageResponse> getSummaryPage(GetCartSummaryPageRequest request) {
    // 1) 사용자 식별 스냅샷 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 사용자 기준 장바구니 요약 페이지 조회
    PageResult<Cart> cartPageResult = queryService.getSummaryPage(
        GetCartSummaryPageQuery.of(
            userIdentitySnapshot.getSub(),
            request.getPageRequest()));

    // 3) 장바구니 요약 페이지 응답 변환
    return GetCartSummaryPageResponse.listOf(cartPageResult);
  }

  @Override
  public PatchCartItemQuantityResponse patchItemQuantity(
      PatchCartItemQuantityRequest request) {
    // 1) 사용자 식별 스냅샷 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 변경 대상 장바구니 항목 조회
    Cart before = queryService.getById(request.getId());

    // 3) 장바구니 항목 수량 변경 정책 검증
    policies.validatePatchItemQuantity(
        request, userIdentitySnapshot, before);

    // 4) 장바구니 항목 수량 변경
    Cart after = commandService.patchItemQuantity(
        PatchCartItemQuantityCommand.of(
            before.getId(),
            request.getQuantity(),
            before.getUnitPrice(),
            before.getVer()));

    // 5) 변경된 장바구니 항목 응답 변환
    return PatchCartItemQuantityResponse.from(after);
  }

  @Override
  public void hardDelete(HardDeleteCartRequest request) {
    // 1) 사용자 식별 스냅샷 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 삭제 요청된 장바구니 항목 목록 조회
    List<Cart> carts = queryService.getAll(
        GetCartQuery.of(request.getItemIdList(), request.getSub()));

    // 3) 장바구니 항목 삭제 정책 검증
    policies.validateHardDelete(request, userIdentitySnapshot, carts);

    // 4) 검증된 장바구니 항목 ID 목록으로 삭제 처리
    commandService.hardDeleteByIdList(
        carts.stream()
            .map(Cart::getId)
            .toList(),
        userIdentitySnapshot.getSub());
  }
}
