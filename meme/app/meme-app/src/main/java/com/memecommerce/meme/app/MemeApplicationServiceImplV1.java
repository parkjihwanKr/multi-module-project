package com.memecommerce.meme.app;

import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.service.MemeCommandServiceV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeApplicationServiceImplV1 implements MemeApplicationServiceV1 {
  private final MemeCommandServiceV1 memeCommandService;

  // 외부 BC
  private final UserQueryOutboundPortV1 userOutboundPort;
}
