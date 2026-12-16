package com.memecommerce.commerce.catalog.app;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.port.usecase.command.MarkCommerceCatalogPolicyViolationCommand;
import com.memecommerce.commerce.catalog.port.usecase.request.MarkCommerceCatalogPolicyViolationRequest;
import java.time.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class MarkCommerceCatalogPolicyViolationTest {
  private static com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1 queries() {
    return (com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1) java.lang.reflect.Proxy.newProxyInstance(
        MarkCommerceCatalogPolicyViolationTest.class.getClassLoader(),
        new Class<?>[]{com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1.class},
        (proxy, method, args) -> {
          if (method.getName().equals("getById")) return com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog.builder()
              .id("PRODUCT#p1").sourceId("p1").sourceType("PRODUCT").catalogType("PRODUCT").status("ON_SALE").build();
          throw new UnsupportedOperationException(method.getName());
        });
  }

  @Test void requiresAdminBeforeInvokingStorage() {
    var captured = new AtomicReference<MarkCommerceCatalogPolicyViolationCommand>();
    var service = new MarkCommerceCatalogPolicyViolationApplicationServiceImplV1(captured::set, queries(), Clock.systemUTC());
    for (String role : new String[]{"USER", "ROLE_USER", "SELLER", "", "admin"}) {
      var failure = assertThrows(CommerceCatalogCustomException.class, () ->
          service.markPolicyViolation(new MarkCommerceCatalogPolicyViolationRequest("PRODUCT#p1", "actor", role)));
      assertEquals(403, failure.getStatus());
    }
    assertNull(captured.get());
  }

  @Test void adminPassesValidatedIdentityAndServerTimeToStorage() {
    var captured = new AtomicReference<MarkCommerceCatalogPolicyViolationCommand>();
    var now = Instant.parse("2026-10-24T00:00:00Z");
    var service = new MarkCommerceCatalogPolicyViolationApplicationServiceImplV1(captured::set, queries(), Clock.fixed(now, ZoneOffset.UTC));
    for (String role : new String[]{"ADMIN", "ROLE_ADMIN"}) {
      var response = service.markPolicyViolation(new MarkCommerceCatalogPolicyViolationRequest("PRODUCT#p1", "actor", role));
      assertEquals("POLICY_VIOLATION", response.getStatus());
      assertFalse(response.isSearchable());
      assertEquals("actor", captured.get().getActorSub());
      assertEquals(now, captured.get().getOccurredAt());
      assertEquals("PRODUCT", captured.get().getSourceType());
    }
  }

  @Test void invalidCatalogIdDoesNotInvokeStorage() {
    var captured = new AtomicReference<MarkCommerceCatalogPolicyViolationCommand>();
    var service = new MarkCommerceCatalogPolicyViolationApplicationServiceImplV1(captured::set, queries(), Clock.systemUTC());
    assertThrows(IllegalArgumentException.class, () ->
        service.markPolicyViolation(new MarkCommerceCatalogPolicyViolationRequest("p1", "actor", "ADMIN")));
    assertNull(captured.get());
  }
}
