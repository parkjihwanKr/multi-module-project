package com.memecommerce.order.infra.burst.prepare.service;

import com.memecommerce.order.infra.burst.prepare.repository.BurstCampaignDdbAdapterV1;
import com.memecommerce.order.port.burst.prepare.BurstCampaignControlServiceV1;
import software.amazon.awssdk.services.applicationautoscaling.ApplicationAutoScalingClient;
import software.amazon.awssdk.services.applicationautoscaling.model.*;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.PutProvisionedConcurrencyConfigRequest;
import software.amazon.awssdk.services.lambda.model.GetProvisionedConcurrencyConfigRequest;
import software.amazon.awssdk.services.lambda.model.ProvisionedConcurrencyStatusEnum;
import software.amazon.awssdk.services.lambda.model.ProvisionedConcurrencyConfigNotFoundException;

public final class BurstCampaignControlServiceImplV1 implements BurstCampaignControlServiceV1 {
  private final BurstCampaignDdbAdapterV1 adapter;
  private final ApplicationAutoScalingClient scaling;
  private final LambdaClient lambda;
  private final String functionName;
  private final int baseline;
  private final boolean pcEnabled;
  public BurstCampaignControlServiceImplV1(BurstCampaignDdbAdapterV1 adapter,
      ApplicationAutoScalingClient scaling, LambdaClient lambda, String functionName, int baseline, boolean pcEnabled) {
    if (baseline < 1) throw new IllegalArgumentException("기본 준비 용량은 1 이상이어야 합니다.");
    this.adapter = adapter; this.scaling = scaling; this.lambda = lambda;
    this.functionName = functionName; this.baseline = baseline; this.pcEnabled = pcEnabled;
  }
  public boolean isClosed() { return adapter.isClosed(); }
  public boolean isCapacityReduced() { return adapter.isCapacityReduced(); }
  public void close(String reason) { adapter.close(reason); }
  public void reduceCapacity() {
    if (!isClosed()) throw new IllegalStateException("행사 접수 종료 후 준비 용량을 축소해야 합니다.");
    if (pcEnabled) {
      // 다음 예약 예열·자동 확장이 종료된 행사를 다시 확장하지 않게 한다.
      scaling.registerScalableTarget(RegisterScalableTargetRequest.builder().serviceNamespace(ServiceNamespace.LAMBDA)
          .scalableDimension(ScalableDimension.LAMBDA_FUNCTION_PROVISIONED_CONCURRENCY)
          .resourceId("function:" + functionName + ":live").minCapacity(baseline).maxCapacity(baseline)
          .suspendedState(SuspendedState.builder().dynamicScalingInSuspended(true)
              .dynamicScalingOutSuspended(true).scheduledScalingSuspended(true).build()).build());
      try {
        var config = lambda.getProvisionedConcurrencyConfig(GetProvisionedConcurrencyConfigRequest.builder()
            .functionName(functionName).qualifier("live").build());
        if (config.requestedProvisionedConcurrentExecutions() != null
            && config.requestedProvisionedConcurrentExecutions() == baseline) {
          if (config.status() == ProvisionedConcurrencyStatusEnum.READY) {
            adapter.markCapacityReduced();
            return;
          }
          if (config.status() == ProvisionedConcurrencyStatusEnum.IN_PROGRESS) return;
        }
      } catch (ProvisionedConcurrencyConfigNotFoundException missing) {
        // 아직 준비 용량이 없으면 아래에서 기본 용량을 요청한다.
      }
      lambda.putProvisionedConcurrencyConfig(PutProvisionedConcurrencyConfigRequest.builder()
          .functionName(functionName).qualifier("live").provisionedConcurrentExecutions(baseline).build());
      // 비동기 조정이 READY가 되었는지는 다음 감시에서 확인한다.
      return;
    }
    // 제어 API 실패 시 이 표시를 저장하지 않아 다음 monitor가 다시 시도한다.
    adapter.markCapacityReduced();
  }
}
