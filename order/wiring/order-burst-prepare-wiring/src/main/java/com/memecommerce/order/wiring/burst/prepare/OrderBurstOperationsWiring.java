package com.memecommerce.order.wiring.burst.prepare;

import com.memecommerce.inventory.wiring.export.InventoryExportWiring;
import com.memecommerce.order.app.burst.prepare.BurstCampaignApplicationServiceImplV1;
import com.memecommerce.order.contract.app.BurstCampaignApplicationServiceV1;
import com.memecommerce.order.infra.burst.prepare.service.BurstCampaignControlServiceImplV1;
import com.memecommerce.order.infra.burst.prepare.repository.BurstCampaignDdbAdapterV1;
import com.memecommerce.platform.aws.autoscaling.AutoscalingClients;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.*;
import java.util.Arrays;

public final class OrderBurstOperationsWiring {
  private OrderBurstOperationsWiring() {}
  public static boolean campaignEnabled() {
    return System.getenv("BURST_CAMPAIGN_PRODUCT_ID") != null
        && !System.getenv("BURST_CAMPAIGN_PRODUCT_ID").isBlank();
  }

  private static final class CampaignHolder {
    private static final BurstCampaignApplicationServiceV1 SERVICE = buildCampaign();
  }

  public static BurstCampaignApplicationServiceV1 campaign() {
    return CampaignHolder.SERVICE;
  }

  private static BurstCampaignApplicationServiceV1 buildCampaign() {
    var ddb = AwsDdbClients.ddbClient();
    var clock = Clock.systemUTC();
    var end = LocalDate.parse(env("BURST_CAMPAIGN_SALE_DATE"))
        .atTime(LocalTime.parse(env("BURST_CAMPAIGN_END_TIME")))
        .atZone(ZoneId.of("Asia/Seoul")).toInstant();
    var control = new BurstCampaignControlServiceImplV1(
        new BurstCampaignDdbAdapterV1(
            ddb,
            env("ORDER_RETRY_TABLE"),
            env("BURST_CAMPAIGN_ID"),
            clock),
        AutoscalingClients.scaling(),
        AutoscalingClients.lambda(),
        env("BURST_INTAKE_FUNCTION_NAME"),
        Integer.parseInt(env("BURST_BASELINE_PC")),
        Boolean.parseBoolean(env("BURST_PC_ENABLED")));

    return new BurstCampaignApplicationServiceImplV1(
        InventoryExportWiring.outboundPort(ddb),
        control,
        env("BURST_CAMPAIGN_PRODUCT_ID"),
        Arrays.stream(env("BURST_CAMPAIGN_INVENTORY_IDS").
                split(","))
            .map(String::trim).toList(),
        end.atZone(ZoneId.of("Asia/Seoul"))
            .toLocalDate().atTime(16, 30)
            .atZone(ZoneId.of("Asia/Seoul"))
            .toInstant(),
        end,
        clock);
  }
  private static String env(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank())
      throw new IllegalStateException(name + " 설정이 필요합니다.");
    return value;
  }
}
