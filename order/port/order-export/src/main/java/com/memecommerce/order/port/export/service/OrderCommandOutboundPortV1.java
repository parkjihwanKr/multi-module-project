package com.memecommerce.order.port.export.service;

import com.memecommerce.order.port.export.usecase.command.PatchItemOwnerNicknameCommand;

public interface OrderCommandOutboundPortV1 {
  void patchItemOwnerNickname(PatchItemOwnerNicknameCommand command);
}
