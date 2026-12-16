package com.memecommerce.emoji.wiring;

import com.memecommerce.emoji.infra.codec.EmojiCursorCodec;
import com.memecommerce.emoji.infra.repository.EmojiQueryRepositoryImplV2;
import com.memecommerce.emoji.infra.service.EmojiQueryServiceImplV1;
import com.memecommerce.emoji.infra.validator.EmojiQueryValidator;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.json.JsonMapperFactory;

public final class EmojiQueryInfraWiring {
  private EmojiQueryInfraWiring() {}

  public static EmojiQueryServiceV1 queryService() {
    return Holder.QUERY;
  }

  private static final class Holder {
    private static final EmojiQueryServiceV1 QUERY = new EmojiQueryServiceImplV1(
        new EmojiQueryRepositoryImplV2(System.getenv().getOrDefault("EMOJIS_TABLE", "memeowhub-emojis"),
            AwsDdbClients.ddbClient(), new EmojiCursorCodec(JsonMapperFactory.defaultMapper()),
            new EmojiQueryValidator()));
  }
}
