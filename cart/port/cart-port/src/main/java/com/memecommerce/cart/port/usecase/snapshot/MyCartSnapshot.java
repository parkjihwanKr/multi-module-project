package com.memecommerce.cart.port.usecase.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class MyCartSnapshot {
  private final int count;

  @Builder
  private MyCartSnapshot(int count) {
    this.count = count;
  }

  public static MyCartSnapshot of(){
    return MyCartSnapshot.builder().build();
  }
}
