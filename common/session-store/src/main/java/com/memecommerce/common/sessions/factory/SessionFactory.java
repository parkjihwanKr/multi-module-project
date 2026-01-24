package com.memecommerce.common.sessions.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.repository.SessionRepositoryImplV1;
import com.memecommerce.common.sessions.service.SessionServiceImplV1;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import java.time.Duration;

public final class SessionFactory {

  private SessionFactory() {}

  private static final SessionServiceV1 INSTANCE = buildFromEnv();

  public static SessionServiceV1 getInstance() {
    return INSTANCE;
  }

  private static SessionServiceV1 buildFromEnv() {
    final String table = getEnvOrDefault("SESSIONS_TABLE_NAME", SessionConstants.MY_SESSION_TABLE);
    final long ttlSec = parseLongOrDefault(System.getenv("SESSION_TTL_SEC"), 86_400L);

    var repo = new SessionRepositoryImplV1(AwsClients.ENH, table, Duration.ofSeconds(ttlSec));
    return new SessionServiceImplV1(repo);
  }

  private static String getEnvOrDefault(String key, String def) {
    var v = System.getenv(key);
    return (v == null || v.isBlank()) ? def : v.trim();
  }

  private static long parseLongOrDefault(String v, long def) {
    try { return (v == null || v.isBlank()) ? def : Long.parseLong(v.trim()); }
    catch (NumberFormatException e) { return def; }
  }

  static SessionServiceV1 _setForTest(SessionServiceV1 testInstance) {
    throw new UnsupportedOperationException(
        "Use a DI hook in tests or provide a TestSessionFactory.");
  }
}