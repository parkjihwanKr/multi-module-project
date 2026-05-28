package com.memecommerce.cart.infra.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.factory.CartFactory;
import com.memecommerce.cart.port.repository.CartAtomicRepositoryV1;
import com.memecommerce.cart.port.service.CartCommandServiceV1;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CartCommandServiceImplV1 implements CartCommandServiceV1 {

  private final Clock clock;
  private final CartFactory factory;
  private final CartAtomicRepositoryV1 atomicRepository;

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

    atomicRepository.create(cart);

    return cart;
  }

  @Override
  public Cart patchItemQuantity(PatchCartItemQuantityCommand command) {
    return atomicRepository.patchItemQuantity(command, getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
