package com.memecommerce.promotion.infra.register.service;

import java.util.List;
import software.amazon.awssdk.services.applicationautoscaling.ApplicationAutoScalingClient;
import software.amazon.awssdk.services.applicationautoscaling.model.*;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.*;

public final class TimeSaleCapacityService {
  private final ApplicationAutoScalingClient scaling;
  private final LambdaClient lambda;
  private final List<String> functions;
  private final int baseline, burst, maximum;
  private final boolean enabled;

  public TimeSaleCapacityService(
      ApplicationAutoScalingClient scaling,
      LambdaClient lambda,
      List<String> functions,
      int baseline,
      int burst,
      int maximum) {
    this(scaling, lambda, functions, baseline, burst, maximum, true);
  }

  public TimeSaleCapacityService(
      ApplicationAutoScalingClient scaling,
      LambdaClient lambda,
      List<String> functions,
      int baseline,
      int burst,
      int maximum,
      boolean enabled) {
    if (baseline < 1 || burst < baseline || maximum < burst)
      throw new IllegalArgumentException("행사 준비 용량 설정이 올바르지 않습니다.");
    this.scaling = scaling;
    this.lambda = lambda;
    this.functions = List.copyOf(functions);
    this.baseline = baseline;
    this.burst = burst;
    this.maximum = maximum;
    this.enabled = enabled;
  }

  public void reconcile(boolean active) {
    if (!enabled) return;
    for (String function : functions) {
      com.memecommerce.common.contract.retry.ExecutionBudget.requireCall(8000);
      scaling.registerScalableTarget(
          RegisterScalableTargetRequest.builder()
              .serviceNamespace(ServiceNamespace.LAMBDA)
              .scalableDimension(ScalableDimension.LAMBDA_FUNCTION_PROVISIONED_CONCURRENCY)
              .resourceId("function:" + function + ":live")
              .minCapacity(active ? burst : baseline)
              .maxCapacity(active ? maximum : baseline)
              .suspendedState(
                  SuspendedState.builder()
                      .dynamicScalingInSuspended(!active)
                      .dynamicScalingOutSuspended(!active)
                      .scheduledScalingSuspended(!active)
                      .build())
              .build());
      int target = active ? burst : baseline;
      try {
        com.memecommerce.common.contract.retry.ExecutionBudget.requireCall(8000);
        var state =
            lambda.getProvisionedConcurrencyConfig(
                GetProvisionedConcurrencyConfigRequest.builder()
                    .functionName(function)
                    .qualifier("live")
                    .build());
        if (state.requestedProvisionedConcurrentExecutions() != null
            && state.status() != ProvisionedConcurrencyStatusEnum.FAILED
            && (active
                ? state.requestedProvisionedConcurrentExecutions() >= target
                : state.requestedProvisionedConcurrentExecutions() == target)) continue;
      } catch (ProvisionedConcurrencyConfigNotFoundException missing) {
      }
      com.memecommerce.common.contract.retry.ExecutionBudget.requireCall(8000);
      lambda.putProvisionedConcurrencyConfig(
          PutProvisionedConcurrencyConfigRequest.builder()
              .functionName(function)
              .qualifier("live")
              .provisionedConcurrentExecutions(target)
              .build());
    }
  }
}
