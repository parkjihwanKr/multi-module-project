package com.memecommerce.product.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeleteProductCommand {
  private final String id;
  private final String userSub;
}
