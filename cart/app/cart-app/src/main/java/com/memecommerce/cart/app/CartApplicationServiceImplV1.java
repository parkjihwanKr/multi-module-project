package com.memecommerce.cart.app;

import com.memecommerce.cart.app.policy.CartPolicies;
import com.memecommerce.cart.app.support.CartTargetSnapshot;
import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.service.CartCommandServiceV1;
import com.memecommerce.cart.port.service.CartQueryServiceV1;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.response.CreateCartItemResponse;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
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
    // 1) 사용자 조회
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) CartItemType에 따른 각각의 스냅샷 도출
    CartTargetSnapshot targetSnapshot = null;
    if (request.getItemType().equals(CartItemType.PRODUCT))
      targetSnapshot = CartTargetSnapshot.productOf(
          productQueryOutboundPort.findOnSaleSnapshotById(request.getItemId()));
    else if (request.getItemType().equals(CartItemType.EMOJI))
      targetSnapshot = CartTargetSnapshot.emojiOf(
          emojiQueryOutboundPort.getSnapshotById(request.getItemId()));
    else
      targetSnapshot = CartTargetSnapshot.memeEmojiOf(
          memeEmojiQueryOutboundPort.getSnapshotById(request.getItemId()));

    // 3) 장바구니 생성 정책에 맞는지 확인
    policies.validateCreate(request, userIdentitySnapshot, targetSnapshot);

    // 4) 장바구니 생성
    Cart cart = commandService.create(
        CreateCartCommand.of(
            userIdentitySnapshot.getSub(), request.getItemType(), request.getItemId(),
            null, null, null, request.getQuantity()));

    // 5) 최종 응답
    return CreateCartItemResponse.from(cart);
  }
}
