package com.memecommerce.inventory.domain.factory;

import com.memecommerce.inventory.domain.entity.Inventory;
import java.time.Clock;

public class InventoryFactory {
  // private final Clock clock;

  private InventoryFactory(){}

  public static Inventory from(){
    return Inventory.Builder.builder().build();
  }
}
