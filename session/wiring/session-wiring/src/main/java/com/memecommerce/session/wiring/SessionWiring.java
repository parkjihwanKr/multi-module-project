package com.memecommerce.session.wiring;

import com.memecomerce.session.infra.export.SessionCommandOutboundPortImplV1;
import com.memecomerce.session.infra.export.SessionQueryOutboundPortImplV1;
import com.memecomerce.session.infra.repository.SessionRepositoryImplV1;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.common.wiring.CommonWiring;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.domain.validator.SessionValidator;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import java.time.Clock;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class SessionWiring {
  private SessionWiring(){}
  private static volatile SessionFactory cachedFactory;
  private static volatile SessionValidator cachedValidator;
  private static volatile SessionQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile SessionCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile SessionRepositoryV1 cachedRepo;
  private static final String ENV_TABLE = System.getenv()
      .getOrDefault("ENV_TABLE", "memecommerce-session");
  private static DynamoDbClient dynamoDbClient() {
    return AwsClients.DDB;
  }

  private static Clock clock() {
    return CommonWiring.clock();
  }

  private static SessionValidator validator(){
    SessionValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedValidator == null) cachedValidator = new SessionValidator();
      return cachedValidator;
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
    SessionQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedQueryOutboundPort == null)
        cachedQueryOutboundPort = new SessionQueryOutboundPortImplV1(sessionRepository());
      return cachedQueryOutboundPort;
    }
  }

  public static SessionCommandOutboundPortV1 sessionCommandOutboundPort(){
    SessionCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedCommandOutboundPort == null)
        cachedCommandOutboundPort = new SessionCommandOutboundPortImplV1(
            clock(), sessionFactory(), sessionRepository());
      return cachedCommandOutboundPort;
    }
  }

  private static SessionRepositoryV1 sessionRepository(){
    SessionRepositoryV1 local = cachedRepo;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedRepo == null) cachedRepo
          = new SessionRepositoryImplV1(dynamoDbClient(), ENV_TABLE, validator());
      return cachedRepo;
    }
  }
}
