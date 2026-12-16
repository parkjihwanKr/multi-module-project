package com.memecommerce.notification.adapters.lambda.payment.email;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.notification.port.email.service.PaymentNotificationApplicationServiceV1;
import java.util.List;
import org.junit.jupiter.api.Test;
class ConsumePaymentNotificationHandlerTest {
  SQSEvent.SQSMessage message(String id, String body) {
    var m = new SQSEvent.SQSMessage(); m.setMessageId(id); m.setBody(body); return m;
  }
  String body(String id) {
    return "{\"sourceEventId\":\"" + id + "\",\"eventType\":\"ORDER_REFUND_COMPLETED\",\"paymentId\":\"payment\",\"orderId\":\"order\",\"sub\":\"user\",\"amount\":\"12000\",\"currency\":\"KRW\"}";
  }
  @Test void partialFailuresPreserveSuccessfulRecords() {
    var service = mock(PaymentNotificationApplicationServiceV1.class);
    doThrow(new IllegalStateException("retry")).when(service).consume(argThat(r -> "fail".equals(r.getSourceEventId())));
    var event = new SQSEvent();
    event.setRecords(List.of(message("one", body("one")), message("json", "{"), message("fail", body("fail")), message("later", body("later"))));
    var response = new ConsumePaymentNotificationHandler(service).handleRequest(event, null);
    assertEquals(List.of("json", "fail"), response.getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
    verify(service).consume(argThat(r -> "later".equals(r.getSourceEventId())));
  }
}
