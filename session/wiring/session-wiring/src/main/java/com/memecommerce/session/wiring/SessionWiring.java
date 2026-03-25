package com.memecommerce.session.wiring;

import com.memecomerce.session.infra.export.SessionQueryOutboundPortImplV1;
import com.memecomerce.session.infra.repository.SessionRepositoryImplV1;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.port.export.SessionOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import java.time.Clock;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class SessionWiring {
  private SessionWiring(){}
  private static volatile SessionFactory cachedFactory;
  private static volatile SessionQueryOutboundPortV1 cachedOutboundPort;
  private static volatile SessionRepositoryV1 cachedRepo;
  private static volatile Clock cachedClock;
  private static final String ENV_TABLE = System.getenv()
      .getOrDefault("ENV_TABLE", "memecommerce-session");
  private static DynamoDbEnhancedClient enhancedClient() {
    return AwsClients.ENH;
  }

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();
      return cachedClock;
    }
  }

  private static SessionFactory sessionFactory(){
    SessionFactory local = cachedFactory;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedFactory == null) cachedFactory = new SessionFactory();
      return cachedFactory;
    }
  }

  public static SessionQueryOutboundPortV1 sessionQueryOutboundPort(){
    SessionQueryOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedOutboundPort == null)
        cachedOutboundPort = new SessionQueryOutboundPortImplV1(
            clock(), sessionFactory(), sessionRepository());
      return cachedOutboundPort;
    }
  }

  private static SessionRepositoryV1 sessionRepository(){
    SessionRepositoryV1 local = cachedRepo;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedRepo == null) cachedRepo = new SessionRepositoryImplV1(enhancedClient(), ENV_TABLE);
      return cachedRepo;
    }
  }
}
