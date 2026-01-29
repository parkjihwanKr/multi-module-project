package com.memecommerce.platform.wiring;

import com.memecomerce.file.wiring.FileWiring;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.order.port.export.OrderOutboundPortV1;
import com.memecommerce.order.port.service.OrderApplicationServiceV2;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.product.port.export.ProductOutboundPortV1;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.wiring.ProductWiring;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.service.UserApplicationServiceV1;
import com.memecommerce.user.wiring.UserWiring;

public final class PlatformWiring {
  private PlatformWiring() {}
  private static volatile UserOutboundPortV1 cachedUserOutboundPort;
  private static volatile FileOutboundPortV1 cachedFileOutboundPort;
  private static volatile ProductOutboundPortV1 cachedProductOutboundPort;
  private static volatile OrderOutboundPortV1 cachedOrderOutboundPort;
  private static volatile InventoryCommandOutboundPortV1 cachedInventoryCommandOutboundPort;
  private static volatile InventoryReservationOutboundPortV1 cachedInventoryReservationOutboundPort;
  // private static volatile PaymentOutboundPortV1 cachedFileOutboundPort;

  public static UserOutboundPortV1 userOutboundPort() {
    if (cachedUserOutboundPort != null) return cachedUserOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedUserOutboundPort == null)
        cachedUserOutboundPort = UserWiring.useOutboundPort();
      return cachedUserOutboundPort;
    }
  }

  public static FileOutboundPortV1 fileOutboundPort() {
    if (cachedFileOutboundPort != null) return cachedFileOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedFileOutboundPort == null)
        cachedFileOutboundPort = FileWiring.useOutboundPort();
      return cachedFileOutboundPort;
    }
  }

  public static ProductOutboundPortV1 productOutboundPort() {
    if (cachedProductOutboundPort != null) return cachedProductOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedProductOutboundPort == null)
        cachedProductOutboundPort = ProductWiring.useOutboundPort();
      return cachedProductOutboundPort;
    }
  }

  public static OrderOutboundPortV1 orderOutboundPort() {
    if (cachedOrderOutboundPort != null) return cachedOrderOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedOrderOutboundPort == null)
        cachedOrderOutboundPort = OrderWiring.useOutboundPort();
      return cachedOrderOutboundPort;
    }
  }

  public static InventoryCommandOutboundPortV1 inventoryCommandOutboundPort() {
    if (cachedInventoryCommandOutboundPort != null) return cachedInventoryCommandOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryCommandOutboundPort == null)
        cachedInventoryCommandOutboundPort = InventoryWiring.useCommandOutboundPort();
      return cachedInventoryCommandOutboundPort;
    }
  }

  public static InventoryReservationOutboundPortV1 inventoryReservationOutboundPort() {
    if (cachedInventoryReservationOutboundPort != null)
      return cachedInventoryReservationOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryReservationOutboundPort == null)
        cachedInventoryReservationOutboundPort
            = InventoryReservationWiring.useOutboundPort();
      return cachedInventoryReservationOutboundPort;
    }
  }

  private static volatile ProductApplicationServiceV1 cachedProductApp;
  private static volatile OrderApplicationServiceV2 cachedOrderApp;
  private static volatile UserApplicationServiceV1 cachedUserApp;
  private static volatile PaymentApplicationServiceV1 cachedPaymentApp;
  private static volatile FileApplicationServiceV1 cachedFileApp;
  public static ProductApplicationServiceV1 productApplicationService() {
    if (cachedProductApp != null) return cachedProductApp;

    synchronized (PlatformWiring.class) {
      if (cachedProductApp == null) {
        cachedProductApp =
            ProductWiring.productApplicationService(
                userOutboundPort(),
                fileOutboundPort()
            );
      }
      return cachedProductApp;
    }
  }

  public static OrderApplicationServiceV2 orderApplicationService() {
    if (cachedOrderApp != null) return cachedOrderApp;

    synchronized (PlatformWiring.class) {
      if (cachedOrderApp == null) {
        cachedOrderApp =
            OrderWiring.orderApplicationService(
                userOutboundPort(), productOutboundPort(),
                inventoryCommandOutboundPort(), inventoryReservationOutboundPort());
      }
      return cachedOrderApp;
    }
  }

  public static UserApplicationServiceV1 userApplicationService() {
    if (cachedUserApp != null) return cachedUserApp;

    synchronized (PlatformWiring.class) {
      if (cachedUserApp == null) {
        cachedUserApp =
            UserWiring.userApplicationService(fileOutboundPort());
      }
      return cachedUserApp;
    }
  }

  public static PaymentApplicationServiceV1 paymentApplicationService() {
    if (cachedPaymentApp != null) return cachedPaymentApp;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentApp == null) {
        cachedPaymentApp =
            PaymentWiring.paymentApplicationService(orderOutboundPort());
      }
      return cachedPaymentApp;
    }
  }

  public static FileApplicationServiceV1 fileApplicationService() {
    if (cachedFileApp != null) return cachedFileApp;

    synchronized (PlatformWiring.class) {
      if (cachedFileApp == null) {
        cachedFileApp =
            FileWiring.fileApplicationService(userOutboundPort());
      }
      return cachedFileApp;
    }
  }
}

