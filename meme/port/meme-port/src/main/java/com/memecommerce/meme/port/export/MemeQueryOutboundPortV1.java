package com.memecommerce.meme.port.export;

import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;

public interface MemeQueryOutboundPortV1 {
  MemeSnapshot getById(String id);
  void existById(String id);
}
