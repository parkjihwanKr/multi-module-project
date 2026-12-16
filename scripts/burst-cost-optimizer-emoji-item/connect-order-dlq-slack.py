"""Audit order DLQ alarms and their common SNS deliveries without changing AWS resources."""
import argparse
import json
import subprocess

ORDER_DLQ_RESOURCES = {
    "OrderPrepareQueueDlq", "OrderOutboxDlq", "OrderExpiryDlq", "OrderOutboxStreamFailureQueue",
    "EmojiItemOrderDlq", "BurstOrderPrepareQueueDlq", "BurstOrderOutboxDlq", "BurstOrderExpiryDlq",
}
COMPANION_DLQ_NAMES = (
    "memeowhub-burst-inventory-outbox-dlq-{}",
    "memeowhub-burst-payment-outbox-dlq-{}",
    "memeowhub-burst-reservation-expiry-failure-{}",
)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--env", choices=("dev", "prod"), default="dev")
    parser.add_argument("--region", default="ap-northeast-2")
    parser.add_argument("--profile", default="")
    parser.add_argument("--order-stacks", nargs="+")
    parser.add_argument("--slack-stack")
    parser.add_argument("--apply", action="store_true", help=argparse.SUPPRESS)
    args = parser.parse_args()
    if args.apply:
        parser.error("Order alarms are managed by CloudFormation through OrderOperationsTopicArn.")
    cli = ["--region", args.region, "--no-cli-pager", "--output", "json"]
    if args.profile:
        cli += ["--profile", args.profile]

    def aws(*arguments):
        result = subprocess.run(["aws", *arguments, *cli], capture_output=True, text=True, check=False)
        if result.returncode:
            raise RuntimeError(result.stderr.strip())
        return json.loads(result.stdout or "{}")

    slack_stack = args.slack_stack or f"memeowhub-slack-dlq-{args.env}"
    slack = aws("cloudformation", "describe-stacks", "--stack-name", slack_stack)["Stacks"][0]
    outputs = {entry["OutputKey"]: entry["OutputValue"] for entry in slack.get("Outputs", [])}
    topic = outputs.get("SnsTopicArn")
    if not topic or not outputs.get("SlackConfigurationArn"):
        parser.error(f"{slack_stack} must expose the SNS topic and Slack configuration ARN.")
    queue_urls = aws("sqs", "list-queues").get("QueueUrls", [])
    active_queues = {url.rsplit("/", 1)[-1] for url in queue_urls}
    stacks = args.order_stacks or [f"memeowhub-order-{args.env}", f"memeowhub-burst-order-{args.env}"]
    queues = {template.format(args.env) for template in COMPANION_DLQ_NAMES}
    missing_stacks = []
    for name in stacks:
        try:
            resources = aws("cloudformation", "list-stack-resources", "--stack-name", name)
        except RuntimeError as error:
            if "ValidationError" not in str(error) or "does not exist" not in str(error):
                raise
            missing_stacks.append(name)
            continue
        queues.update(resource["PhysicalResourceId"].rsplit("/", 1)[-1]
                      for resource in resources["StackResourceSummaries"]
                      if resource["ResourceType"] == "AWS::SQS::Queue"
                      and resource["LogicalResourceId"] in ORDER_DLQ_RESOURCES
                      and resource.get("PhysicalResourceId"))
    present = sorted(queues & active_queues)
    alarms_by_queue = {}
    for prefix in (f"memeowhub-order-monitoring-{args.env}-", "memeowhub-burst-order-", "memeowhub-admin-dlq-"):
        response = aws("cloudwatch", "describe-alarms", "--alarm-name-prefix", prefix)
        for alarm in response.get("MetricAlarms", []):
            if alarm.get("Namespace") != "AWS/SQS" or alarm.get("MetricName") != "ApproximateNumberOfMessagesVisible":
                continue
            for dimension in alarm.get("Dimensions", []):
                if dimension.get("Name") == "QueueName" and dimension.get("Value") in present:
                    alarms_by_queue.setdefault(dimension["Value"], []).append({
                        "name": alarm["AlarmName"],
                        "connected": alarm["ActionsEnabled"] and topic in alarm.get("AlarmActions", []),
                    })
    print(json.dumps({"topic": topic,
                      "queues": [{"name": queue, "alarms": alarms_by_queue.get(queue, [])} for queue in present],
                      "missingStacks": missing_stacks, "undeployedQueues": sorted(queues - active_queues)}, indent=2))


if __name__ == "__main__":
    main()

