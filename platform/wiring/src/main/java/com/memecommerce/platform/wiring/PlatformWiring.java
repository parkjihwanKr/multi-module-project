package com.memecommerce.platform.wiring;

import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.wiring.FileWiring;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.wiring.ProductWiring;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.service.AuthServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.wiring.UserWiring;

public final class PlatformWiring {
  private PlatformWiring() {}
  private static volatile UserOutboundPortV1 cachedUserOutboundPort;
  private static volatile FileOutboundPortV1 cachedFileOutboundPort;
  private static volatile ProductQueryOutboundPortV1 cachedProductQueryOutboundPort;
  private static volatile ProductCommandOutboundPortV1 cachedProductCommandOutboundPort;
  private static volatile OrderQueryOutboundPortV1 cachedOrderOutboundPort;
  private static volatile InventoryQueryOutboundPortV1 cachedInventoryQueryOutboundPort;
  private static volatile InventoryCommandOutboundPortV1 cachedInventoryCommandOutboundPort;
  private static volatile InventoryReservationCommandOutboundPortV1 cachedInventoryReservationOutboundPort;
  private static volatile InventoryReservationQueryOutboundPortV1
      cachedInventoryReservationQueryOutboundPort;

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

  public static ProductQueryOutboundPortV1 productQueryOutboundPort() {
    if (cachedProductQueryOutboundPort != null) return cachedProductQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedProductQueryOutboundPort == null)
        cachedProductQueryOutboundPort = ProductWiring.useQueryOutboundPort();
      return cachedProductQueryOutboundPort;
    }
  }

  public static ProductCommandOutboundPortV1 productCommandOutboundPort() {
    if (cachedProductCommandOutboundPort != null) return cachedProductCommandOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedProductCommandOutboundPort == null)
        cachedProductCommandOutboundPort = ProductWiring.useCommandOutboundPort();
      return cachedProductCommandOutboundPort;
    }
  }

  public static OrderQueryOutboundPortV1 orderOutboundPort() {
    if (cachedOrderOutboundPort != null) return cachedOrderOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedOrderOutboundPort == null)
        cachedOrderOutboundPort = OrderWiring.useOutboundPort();
      return cachedOrderOutboundPort;
    }
  }

  public static InventoryQueryOutboundPortV1 inventoryQueryOutboundPort() {
    if (cachedInventoryQueryOutboundPort != null) return cachedInventoryQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryQueryOutboundPort == null)
        cachedInventoryQueryOutboundPort = InventoryWiring.useQueryOutboundPort();
      return cachedInventoryQueryOutboundPort;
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

  public static InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort() {
    if (cachedInventoryReservationOutboundPort != null)
      return cachedInventoryReservationOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryReservationOutboundPort == null)
        cachedInventoryReservationOutboundPort
            = InventoryReservationWiring.useOutboundPort();
      return cachedInventoryReservationOutboundPort;
    }
  }

  public static InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort(){
    if (cachedInventoryReservationQueryOutboundPort != null)
      return cachedInventoryReservationQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryReservationQueryOutboundPort == null)
        cachedInventoryReservationQueryOutboundPort
            = InventoryReservationWiring.useQueryOutboundPort();
      return cachedInventoryReservationQueryOutboundPort;
    }
  }

  // Product BC
  private static volatile ProductServiceV1 cachedProductService;
  private static volatile ProductApplicationServiceV1 cachedProductApp;

  // Order BC
  private static volatile OrderApplicationServiceV2 cachedOrderApp;
  private static volatile OrderEventApplicationServiceV1 cachedOrderEventApp;
  private static volatile OrderServiceV1 cachedOrderService;
  private static volatile OrderOutboxProcessorServiceV1 cachedOrderOutboxProcessorService;

  // User BC
  private static volatile UserServiceV1 cachedUserService;
  private static volatile AuthServiceV1 cachedAuthService;
  private static volatile UserApplicationServiceV1 cachedUserApp;
  private static volatile AuthApplicationServiceV1 cachedAuthApp;

  // Session BC
  private static volatile SessionQueryOutboundPortV1 cachedSessionOutboundPort;


  // File BC
  private static volatile FileApplicationServiceV1 cachedFileApp;
  private static volatile FileOutboxProcessorServiceV1 cachedFileOutboxProcessorService;

  // Payment BC
  private static volatile PaymentApplicationServiceV1 cachedPaymentApp;
  private static volatile PaymentEventApplicationServiceV1 cachedPaymentEventApp;
  private static volatile PaymentQueryOutboundPortV1 cachedPaymentQueryOutboundPort;
  private static volatile PaymentCommandOutboundPortV1 cachedPaymentCommandOutboundPort;
  private static volatile PaymentOutboxProcessorServiceV1 cachedPaymentOutboxProcessorService;

  public static ProductApplicationServiceV1 productApplicationService() {
    if (cachedProductApp != null) return cachedProductApp;

    synchronized (PlatformWiring.class) {
      if (cachedProductApp == null) {
        cachedProductApp =
            ProductWiring.productApplicationService(
                userOutboundPort(),
                fileOutboundPort(),
                inventoryQueryOutboundPort()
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
                userOutboundPort(), productQueryOutboundPort(),
                inventoryReservationOutboundPort(), inventoryQueryOutboundPort(),
                paymentQueryOutboundPort(), paymentCommandOutboundPort());
      }
      return cachedOrderApp;
    }
  }

  public static OrderEventApplicationServiceV1 orderEventApplicationService() {
    if (cachedOrderEventApp != null) return cachedOrderEventApp;

    synchronized (PlatformWiring.class) {
      if (cachedOrderEventApp == null) {
        cachedOrderEventApp =
            OrderWiring.orderEventApplicationService(
                userOutboundPort(), productQueryOutboundPort(),
                inventoryReservationOutboundPort(), inventoryQueryOutboundPort(),
                paymentQueryOutboundPort(), paymentCommandOutboundPort());
      }
      return cachedOrderEventApp;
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

  public static AuthApplicationServiceV1 authApplicationService() {
    if (cachedAuthApp != null) return cachedAuthApp;

    synchronized (PlatformWiring.class) {
      if (cachedAuthApp == null) {
        cachedAuthApp
            = UserWiring.authApplicationService(sessionOutboundPort());
      }
      return cachedAuthApp;
    }
  }

  public static SessionQueryOutboundPortV1 sessionOutboundPort() {
    if (cachedSessionOutboundPort != null) return cachedSessionOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedSessionOutboundPort == null)
        cachedSessionOutboundPort = SessionWiring.sessionQueryOutboundPort();
      return cachedSessionOutboundPort;
    }
  }

  public static PaymentApplicationServiceV1 paymentApplicationService() {
    if (cachedPaymentApp != null) return cachedPaymentApp;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentApp == null) {
        cachedPaymentApp =
            PaymentWiring.paymentApplicationService(
                productQueryOutboundPort(), orderOutboundPort(),
                inventoryQueryOutboundPort(), inventoryReservationQueryOutboundPort());
      }
      return cachedPaymentApp;
    }
  }

  public static PaymentEventApplicationServiceV1 paymentEventApplicationService() {
    if (cachedPaymentEventApp != null) return cachedPaymentEventApp;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentEventApp == null) {
        cachedPaymentEventApp =
            PaymentWiring.paymentEventApplicationService(
                productQueryOutboundPort(),
                orderOutboundPort(),
                inventoryQueryOutboundPort(),
                inventoryReservationQueryOutboundPort());
      }
      return cachedPaymentEventApp;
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

  public static OrderOutboxProcessorServiceV1 orderOutboxProcessorService() {
    if (cachedOrderOutboxProcessorService != null) return cachedOrderOutboxProcessorService;

    synchronized (PlatformWiring.class) {
      if (cachedOrderOutboxProcessorService == null) {
        cachedOrderOutboxProcessorService =
            OrderWiring.orderOutboxProcessorService();
      }
      return cachedOrderOutboxProcessorService;
    }
  }

  public static UserServiceV1 userService(){
    if (cachedUserService != null) return cachedUserService;

    synchronized (PlatformWiring.class) {
      if (cachedUserService == null) {
        cachedUserService = UserWiring.userService();
      }
      return cachedUserService;
    }
  }

  public static AuthServiceV1 authService(){
    if (cachedAuthService != null) return cachedAuthService;

    synchronized (PlatformWiring.class) {
      if (cachedAuthService == null) {
        cachedAuthService = UserWiring.authService();
      }
      return cachedAuthService;
    }
  }

  public static ProductServiceV1 productService(){
    if (cachedProductService != null) return cachedProductService;

    synchronized (PlatformWiring.class) {
      if (cachedProductService == null) {
        cachedProductService = ProductWiring.productService();
      }
      return cachedProductService;
    }
  }

  public static OrderServiceV1 orderService(){
    if (cachedOrderService != null) return cachedOrderService;

    synchronized (PlatformWiring.class) {
      if (cachedOrderService == null) {
        cachedOrderService = OrderWiring.orderService();
      }
      return cachedOrderService;
    }
  }

  public static FileOutboxProcessorServiceV1 fileOutboxProcessorService() {
    if (cachedFileOutboxProcessorService != null) return cachedFileOutboxProcessorService;

    synchronized (PlatformWiring.class) {
      if (cachedFileOutboxProcessorService == null) {
        cachedFileOutboxProcessorService = FileWiring.fileOutboxProcessorService();
      }
      return cachedFileOutboxProcessorService;
    }
  }

  public static PaymentQueryOutboundPortV1 paymentQueryOutboundPort(){
    if (cachedPaymentQueryOutboundPort != null) return cachedPaymentQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentQueryOutboundPort == null) {
        cachedPaymentQueryOutboundPort = PaymentWiring.paymentQueryOutboundPort();
      }
      return cachedPaymentQueryOutboundPort;
    }
  }

  public static PaymentCommandOutboundPortV1 paymentCommandOutboundPort(){
    if (cachedPaymentCommandOutboundPort != null) return cachedPaymentCommandOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentCommandOutboundPort == null) {
        cachedPaymentCommandOutboundPort = PaymentWiring.paymentCommandOutboundPort();
      }
      return cachedPaymentCommandOutboundPort;
    }
  }

  public static PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService(){
    if (cachedPaymentOutboxProcessorService != null)
      return cachedPaymentOutboxProcessorService;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentOutboxProcessorService == null) {
        cachedPaymentOutboxProcessorService = PaymentWiring.paymentOutboxProcessorService();
      }
      return cachedPaymentOutboxProcessorService;
    }
  }
}

