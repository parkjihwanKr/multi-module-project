package com.memecommerce.order.infra.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.order.infra.burst.prepare.repository.BurstCampaignDdbAdapterV1;
import com.memecommerce.order.infra.burst.prepare.service.BurstCampaignControlServiceImplV1;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.applicationautoscaling.ApplicationAutoScalingClient;
import software.amazon.awssdk.services.applicationautoscaling.model.RegisterScalableTargetRequest;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.*;

class BurstCampaignControlServiceTest {
  final BurstCampaignDdbAdapterV1 adapter = mock(BurstCampaignDdbAdapterV1.class);
  final ApplicationAutoScalingClient scaling = mock(ApplicationAutoScalingClient.class);
  final LambdaClient lambda = mock(LambdaClient.class);
  BurstCampaignControlServiceImplV1 service(boolean enabled) {
    return new BurstCampaignControlServiceImplV1(adapter, scaling, lambda, "intake", 1, enabled);
  }
  @Test void openSaleCannotBeReduced() {
    assertThrows(IllegalStateException.class, () -> service(true).reduceCapacity());
    verifyNoInteractions(scaling, lambda);
  }
  @Test void reductionWaitsForReadyAndSuspendsAllExpansion() {
    when(adapter.isClosed()).thenReturn(true);
    when(lambda.getProvisionedConcurrencyConfig(any(GetProvisionedConcurrencyConfigRequest.class)))
        .thenReturn(GetProvisionedConcurrencyConfigResponse.builder().requestedProvisionedConcurrentExecutions(100)
            .status(ProvisionedConcurrencyStatusEnum.READY).build())
        .thenReturn(GetProvisionedConcurrencyConfigResponse.builder().requestedProvisionedConcurrentExecutions(1)
            .status(ProvisionedConcurrencyStatusEnum.READY).build());
    service(true).reduceCapacity(); verify(adapter, never()).markCapacityReduced();
    service(true).reduceCapacity(); verify(adapter).markCapacityReduced();
    var captor = ArgumentCaptor.forClass(RegisterScalableTargetRequest.class);
    verify(scaling, times(2)).registerScalableTarget(captor.capture());
    var request = captor.getValue(); assertEquals(1, request.minCapacity()); assertEquals(1, request.maxCapacity());
    assertEquals("function:intake:live", request.resourceId());
    assertTrue(request.suspendedState().dynamicScalingOutSuspended());
    assertTrue(request.suspendedState().scheduledScalingSuspended());
    verify(lambda, times(1)).putProvisionedConcurrencyConfig(any(PutProvisionedConcurrencyConfigRequest.class));
  }
  @Test void failedControlApiKeepsReductionPending() {
    when(adapter.isClosed()).thenReturn(true);
    when(scaling.registerScalableTarget(any(RegisterScalableTargetRequest.class))).thenThrow(new IllegalStateException("제어 실패"));
    assertThrows(IllegalStateException.class, () -> service(true).reduceCapacity());
    verify(adapter, never()).markCapacityReduced(); verifyNoInteractions(lambda);
  }
  @Test void inProgressDoesNotRestartProvisioning() {
    when(adapter.isClosed()).thenReturn(true);
    when(lambda.getProvisionedConcurrencyConfig(any(GetProvisionedConcurrencyConfigRequest.class)))
        .thenReturn(GetProvisionedConcurrencyConfigResponse.builder().requestedProvisionedConcurrentExecutions(1)
            .status(ProvisionedConcurrencyStatusEnum.IN_PROGRESS).build());
    service(true).reduceCapacity(); verify(adapter, never()).markCapacityReduced();
    verify(lambda, never()).putProvisionedConcurrencyConfig(any(PutProvisionedConcurrencyConfigRequest.class));
  }
  @Test void snapstartModeDoesNotModifyProvisionedConcurrency() {
    when(adapter.isClosed()).thenReturn(true); service(false).reduceCapacity();
    verifyNoInteractions(scaling, lambda); verify(adapter).markCapacityReduced();
  }
}
