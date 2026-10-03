package com.memecommerce.commerce.catalog.infra.consumer.event;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class CommerceCatalogConsumerQueueTemplateTest {

  @Test
  void failedConsumerMessageIsRetriedAfterFiveMinutesAndEventuallySentToDlq()
      throws IOException {
    String template = Files.readString(findTemplate());

    String consumerQueue = resourceBlock(template, "CommerceCatalogConsumerQueue");
    assertTrue(consumerQueue.contains("VisibilityTimeout: 300"));
    assertTrue(consumerQueue.contains("deadLetterTargetArn: !GetAtt CommerceCatalogConsumerDlq.Arn"));
    assertTrue(consumerQueue.contains("maxReceiveCount: 5"));

    String consumerDlq = resourceBlock(template, "CommerceCatalogConsumerDlq");
    assertTrue(consumerDlq.contains("QueueName: !Sub \"commerce-catalog-consumer-dlq-${DeployEnv}\""));
    assertTrue(consumerDlq.contains("MessageRetentionPeriod: 1209600"));
  }

  private static Path findTemplate() {
    Path current = Path.of("").toAbsolutePath();
    while (current != null) {
      Path template = current.resolve("infra/cfn/commercecatalog/commerce.catalog.yml");
      if (Files.isRegularFile(template)) {
        return template;
      }
      current = current.getParent();
    }
    throw new IllegalStateException("commerce catalog CloudFormation template을 찾을 수 없습니다.");
  }

  private static String resourceBlock(String template, String resourceName) {
    String start = "  " + resourceName + ":";
    int startIndex = template.indexOf(start);
    assertTrue(startIndex >= 0, () -> resourceName + " 리소스가 존재해야 합니다.");

    Matcher nextResource =
        Pattern.compile("(?m)^ {2}[^\\s].*:$")
            .matcher(template)
            .region(startIndex + start.length(), template.length());
    int nextResourceIndex = nextResource.find() ? nextResource.start() : -1;
    return nextResourceIndex < 0
        ? template.substring(startIndex)
        : template.substring(startIndex, nextResourceIndex);
  }
}
