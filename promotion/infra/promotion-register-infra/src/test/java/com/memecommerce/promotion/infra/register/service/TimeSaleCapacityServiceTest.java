package com.memecommerce.promotion.infra.register.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.applicationautoscaling.ApplicationAutoScalingClient;
import software.amazon.awssdk.services.applicationautoscaling.model.RegisterScalableTargetRequest;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.*;

class TimeSaleCapacityServiceTest {
  private final ApplicationAutoScalingClient scaling=mock(ApplicationAutoScalingClient.class);
  private final LambdaClient lambda=mock(LambdaClient.class);
  private final TimeSaleCapacityService service=new TimeSaleCapacityService(scaling,lambda,List.of("intake"),1,100,200);

  @Test void developmentDoesNotAllocateCapacityForActiveOrInactiveStock() {
    var disabled = new TimeSaleCapacityService(scaling, lambda, List.of("intake"), 1, 100, 200, false);
    disabled.reconcile(true);
    disabled.reconcile(false);
    verifyNoInteractions(scaling, lambda);
  }

  @Test void activeStockPreparesCapacityAndUnblocksScaling() {
    when(lambda.getProvisionedConcurrencyConfig(any(GetProvisionedConcurrencyConfigRequest.class)))
        .thenThrow(ProvisionedConcurrencyConfigNotFoundException.builder().build());
    service.reconcile(true);
    var request=ArgumentCaptor.forClass(RegisterScalableTargetRequest.class);
    verify(scaling).registerScalableTarget(request.capture());
    assertEquals(100,request.getValue().minCapacity());
    assertEquals(200,request.getValue().maxCapacity());
    assertFalse(request.getValue().suspendedState().scheduledScalingSuspended());
    var pc=ArgumentCaptor.forClass(PutProvisionedConcurrencyConfigRequest.class);
    verify(lambda).putProvisionedConcurrencyConfig(pc.capture());
    assertEquals(100,pc.getValue().provisionedConcurrentExecutions());
  }
  @Test void noActiveStockReturnsToBaselineWithoutSubmittingSamePcRequest() {
    when(lambda.getProvisionedConcurrencyConfig(any(GetProvisionedConcurrencyConfigRequest.class)))
        .thenReturn(GetProvisionedConcurrencyConfigResponse.builder().requestedProvisionedConcurrentExecutions(1)
            .status(ProvisionedConcurrencyStatusEnum.READY).build());
    service.reconcile(false);
    var request=ArgumentCaptor.forClass(RegisterScalableTargetRequest.class);
    verify(scaling).registerScalableTarget(request.capture());
    assertEquals(1,request.getValue().maxCapacity());
    assertTrue(request.getValue().suspendedState().dynamicScalingOutSuspended());
    verify(lambda,never()).putProvisionedConcurrencyConfig(any(PutProvisionedConcurrencyConfigRequest.class));
  }
}
