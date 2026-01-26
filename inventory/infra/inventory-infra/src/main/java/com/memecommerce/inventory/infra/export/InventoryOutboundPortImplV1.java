package com.memecommerce.inventory.infra.export;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.domain.factory.InventoryFactory;
import com.memecommerce.inventory.port.export.InventoryOutboundPortV1;
import com.memecommerce.inventory.port.repository.InventoryCrudRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryTxnRepositoryV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.inventory.port.usecase.command.InventoryDecreaseCommand;
import lombok.RequiredArgsConstructor;

@Deprecated(since = "2026-01-24", forRemoval = true)
@RequiredArgsConstructor
public class InventoryOutboundPortImplV1 implements InventoryOutboundPortV1 {

  private final InventoryFactory inventoryFactory;
  private final InventoryCrudRepositoryV1 inventoryCrudRepository;
  private final InventoryTxnRepositoryV1 inventoryTxnRepository;

  @Override
  public InventorySnapshot create(String productId, Long quantity) {
    Inventory inventory = inventoryFactory.from(productId, quantity);
    inventoryCrudRepository.create(inventory);
    return InventorySnapshot.from(inventory);
  }

  @Override
  public InventorySnapshot findByProductId(String productId) {
    Inventory inventory = inventoryCrudRepository.findById(productId)
        .orElseThrow(() -> new InventoryCustomException(InventoryExceptionCode.NOT_FOUND));
    return InventorySnapshot.from(inventory);
  }

  @Override
  public InventorySnapshot decrease(InventoryDecreaseCommand command, String mode) {
    DecreaseMode m = DecreaseMode.from(mode);

    return switch (m) {
      case PREPARE -> {
        Inventory updated = inventoryTxnRepository.decrease(
            command.getProductId(),
            command.getReservedQty()
        );
        yield InventorySnapshot.from(updated);
      }

      case REUSE -> {
        Inventory inventory = inventoryCrudRepository.findById(command.getProductId())
            .orElseThrow(() -> new InventoryCustomException(InventoryExceptionCode.NOT_FOUND));
        yield InventorySnapshot.from(inventory);
      }

      case OVERWRITE -> {
        Inventory prev = inventoryCrudRepository.findById(command.getProductId())
            .orElseThrow(() -> new InventoryCustomException(InventoryExceptionCode.NOT_FOUND));

        long prevReserved = safeLong(prev.getReservedQty());
        long currReserved = safeLong(command.getReservedQty());

        long delta = currReserved - prevReserved;

        if (delta == 0L)
          yield InventorySnapshot.from(prev);

        // delta > 0 : 추가로 더 잠가야 함 => decrease(delta)
        // delta < 0 : 일부를 풀어야 함     => increase(-delta)
        Inventory updated = (delta > 0)
            ? inventoryTxnRepository.decrease(command.getProductId(), delta)
            : inventoryTxnRepository.increase(command.getProductId(), -delta);

        yield InventorySnapshot.from(updated);
      }
    };
  }

  @Override
  public InventorySnapshot restore(InventoryDecreaseCommand command) {
    return null;
  }

  private static long safeLong(Long v) {
    return v == null ? 0L : v;
  }
}
