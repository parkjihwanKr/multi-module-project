package com.memecommerce.cart.infra.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.factory.CartFactory;
import com.memecommerce.cart.port.repository.CartAtomicRepositoryV1;
import com.memecommerce.cart.port.repository.CartTxnRepositoryV1;
import com.memecommerce.cart.port.service.CartCommandServiceV1;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CartCommandServiceImplV1 implements CartCommandServiceV1 {

  private final Clock clock;
  private final CartFactory factory;
  private final CartAtomicRepositoryV1 atomicRepository;
  private final CartTxnRepositoryV1 txnRepository;

  @Override
  public Cart create(CreateCartCommand command) {
    Cart cart = factory.of(
        command.getSub(),
        command.getItemType(),
        command.getItemId(),
        command.getTitle(),
        command.getThumbnailImageKey(),
        command.getQuantity(),
        command.getUnitPrice(),
        getNow());

    txnRepository.create(cart);

    return cart;
  }

  @Override
  public Cart patchItemQuantity(PatchCartItemQuantityCommand command) {
    return atomicRepository.patchItemQuantity(command, getNow());
  }

  @Override
  public void hardDeleteByIdList(List<String> idList, String sub) {
    txnRepository.hardDeleteByIdList(idList, sub, getNow());
  }
  private Instant getNow(){
    return Instant.now(clock);
  }
}
