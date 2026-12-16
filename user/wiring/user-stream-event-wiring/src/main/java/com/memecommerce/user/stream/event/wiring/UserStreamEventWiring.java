package com.memecommerce.user.stream.event.wiring;

import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.infra.stream.event.service.UserStreamEventServiceImplV1;
import com.memecommerce.user.port.stream.event.service.UserStreamEventServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.util.Optional;

public class UserStreamEventWiring {
  private UserStreamEventWiring(){}
  private static final String queueUrl = Optional.ofNullable(System.getenv("USER_OUTBOX_QUEUE_URL"))
      .orElse("memeowhub-user-outbox.fifo");
  private static final LazyWiring<UserStreamEventServiceV1> cachedService =
      new LazyWiring<>(UserStreamEventWiring.class);

  public static UserStreamEventServiceV1 streamService() {
    return cachedService.get(
        () ->
            new UserStreamEventServiceImplV1(
                new SqsEventPublisher(JsonMapperFactory.defaultMapper()), queueUrl));
  }
}
