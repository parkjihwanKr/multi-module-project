package com.memecommerce.emoji.wiring;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.emoji.app.GetEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.policy.get.GetEmojiPolicyImplV1;
import com.memecommerce.emoji.port.app.GetEmojiApplicationServiceV1;

public final class EmojiQueryWiring {
  private EmojiQueryWiring() {}

  public static GetEmojiApplicationServiceV1 applicationService() {
    return new GetEmojiApplicationServiceImplV1(new GetEmojiPolicyImplV1(),
        EmojiQueryInfraWiring.queryService(), CommerceMetricExportWiring.commandOutboundPort());
  }
}
