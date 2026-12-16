package com.memecommerce.cart.app;

import com.memecommerce.cart.app.policy.CartPolicies;
import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartStatus;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.service.CartCommandServiceV1;
import com.memecommerce.cart.port.service.CartQueryServiceV1;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.GetCartSummaryPageRequest;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import com.memecommerce.cart.port.usecase.response.CreateCartItemResponse;
import com.memecommerce.cart.port.usecase.response.GetCartSummaryPageResponse;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CartApplicationServiceImplV1 implements CartApplicationServiceV1 {

  private final CartPolicies policies;
  private final CartQueryServiceV1 queryService;
  private final CartCommandServiceV1 commandService;

  private final CommerceCatalogQueryOutboundPortV1 commerceCatalogQueryOutboundPort;

  @Override
  public CreateCartItemResponse createItem(CreateCartItemRequest request) {
    // 1) 판매 가능한 카탈로그 스냅샷 조회
    CommerceCatalogSnapshot targetSnapshot =
        commerceCatalogQueryOutboundPort.getSnapshotByTarget(
            GetCommerceCatalogQuery.of(request.getItemId(), request.getItemType().name()));

    // 2) 장바구니 항목 생성 정책 검증
    policies.validateCreate(request, targetSnapshot);

    // 3) 장바구니 항목 생성
    Cart cart = commandService.create(
        CreateCartCommand.of(
            request.getSub(),
            request.getItemType(),
            request.getItemId(),
            targetSnapshot.getName(),
            targetSnapshot.getThumbnailImageKey(),
            targetSnapshot.getPrice()));

    // 4) 생성된 장바구니 항목 응답 변환
    return CreateCartItemResponse.from(cart);
  }

  @Override
  public PageResult<GetCartSummaryPageResponse> getSummaryPage(GetCartSummaryPageRequest request) {
    // 1) 사용자 기준 장바구니 요약 페이지 조회
    PageResult<Cart> cartPageResult = queryService.getSummaryPage(
        GetCartSummaryPageQuery.of(
            request.getSub(),
            request.getPageRequest(),
            parseStatus(request.getStatus())));

    // 2) 장바구니 요약 페이지 응답 변환
    return GetCartSummaryPageResponse.listOf(cartPageResult);
  }

  private CartStatus parseStatus(String status) {
    if (status == null) return null;
    try {
      return CartStatus.valueOf(status);
    } catch (IllegalArgumentException exception) {
      throw new CartCustomException(CartExceptionCode.UNSUPPORTED_CART_STATUS);
    }
  }

  @Override
  public void hardDelete(HardDeleteCartRequest request) {
    // 1) 삭제 요청된 장바구니 항목 목록 조회
    List<Cart> carts = queryService.getAll(
        GetCartQuery.of(request.getItemIdList(), request.getSub()));

    // 2) 장바구니 항목 삭제 정책 검증
    policies.validateHardDelete(request, carts);

    // 3) 검증된 장바구니 항목 ID 목록으로 삭제 처리
    commandService.hardDeleteByIdList(carts, request.getSub());
  }
}
