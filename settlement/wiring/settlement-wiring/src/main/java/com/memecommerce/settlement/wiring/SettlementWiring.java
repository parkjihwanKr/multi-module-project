package com.memecommerce.settlement.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import com.memecommerce.settlement.app.GetSettlementPolicyApplicationServiceImplV1;
import com.memecommerce.settlement.contract.app.GetSettlementPolicyApplicationServiceV1;
import com.memecommerce.settlement.app.AcceptSettlementPolicyApplicationServiceImplV1;
import com.memecommerce.settlement.contract.app.AcceptSettlementPolicyApplicationServiceV1;
import com.memecommerce.settlement.app.GetSettlementPageApplicationServiceImplV1;
import com.memecommerce.settlement.contract.app.GetSettlementPageApplicationServiceV1;
import com.memecommerce.settlement.app.RecordSettlementPayoutApplicationServiceImplV1;
import com.memecommerce.settlement.contract.app.RecordSettlementPayoutApplicationServiceV1;
import com.memecommerce.settlement.app.CaptureOrderSettlementApplicationServiceImplV1;
import com.memecommerce.settlement.contract.app.CaptureOrderSettlementApplicationServiceV1;
import com.memecommerce.settlement.app.policy.SettlementCommissionPolicy;
import com.memecommerce.settlement.infra.repository.SettlementPolicyS3AdapterV1;
import com.memecommerce.settlement.infra.repository.SettlementQueryDdbAdapterV1;
import com.memecommerce.settlement.infra.repository.SettlementTxnDdbAdapterV1;
import com.memecommerce.settlement.infra.service.SettlementConsentOutboundPortImplV1;
import com.memecommerce.settlement.infra.service.SettlementLedgerServiceImplV1;
import com.memecommerce.settlement.infra.service.SettlementPolicyDocumentServiceImplV1;
import com.memecommerce.settlement.port.export.SettlementConsentOutboundPortV1;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public final class SettlementWiring {
  private static final LazyWiring<ApplicationServices> APPLICATIONS =
      new LazyWiring<>(SettlementWiring.class);
  private static final LazyWiring<SettlementConsentOutboundPortV1> CONSENT_PORT =
      new LazyWiring<>(SettlementWiring.class);

  private SettlementWiring() {}

  public static ApplicationServices applicationServices() {
    return APPLICATIONS.get(SettlementWiring::createApplicationServices);
  }

  public static SettlementConsentOutboundPortV1 consentOutboundPort() {
    return CONSENT_PORT.get(SettlementWiring::createConsentOutboundPort);
  }

  private static ApplicationServices createApplicationServices() {
    var policy = new SettlementCommissionPolicy(Instant.parse(
        Objects.requireNonNull(System.getenv("SETTLEMENT_EFFECTIVE_AT"), "SETTLEMENT_EFFECTIVE_AT")));
    var table = Objects.requireNonNull(System.getenv("SETTLEMENT_TABLE"), "SETTLEMENT_TABLE");
    var client = AwsDdbClients.ddbClient();
    var ledger = new SettlementLedgerServiceImplV1(
        new SettlementQueryDdbAdapterV1(client, table), new SettlementTxnDdbAdapterV1(client, table));
    var documents = new SettlementPolicyDocumentServiceImplV1(
        new SettlementPolicyS3AdapterV1(System.getenv("SETTLEMENT_POLICY_BUCKET")));
    var clock = Clock.systemUTC();
    return new ApplicationServices(new GetSettlementPolicyApplicationServiceImplV1(ledger, policy, documents),
        new AcceptSettlementPolicyApplicationServiceImplV1(ledger, policy, clock),
        new GetSettlementPageApplicationServiceImplV1(ledger),
        new RecordSettlementPayoutApplicationServiceImplV1(ledger, clock),
        new CaptureOrderSettlementApplicationServiceImplV1(ledger, policy));
  }

  private static SettlementConsentOutboundPortV1 createConsentOutboundPort() {
    String table = System.getenv("SETTLEMENT_CONSENT_TABLE");
    if (table == null || table.isBlank()) return userId -> true;
    return new SettlementConsentOutboundPortImplV1(
        new SettlementQueryDdbAdapterV1(AwsDdbClients.ddbClient(), table), SettlementCommissionPolicy.VERSION);
  }

  public record ApplicationServices(
      GetSettlementPolicyApplicationServiceV1 getPolicy,
      AcceptSettlementPolicyApplicationServiceV1 acceptPolicy,
      GetSettlementPageApplicationServiceV1 getPage,
      RecordSettlementPayoutApplicationServiceV1 recordPayout,
      CaptureOrderSettlementApplicationServiceV1 captureOrder) {}
}
