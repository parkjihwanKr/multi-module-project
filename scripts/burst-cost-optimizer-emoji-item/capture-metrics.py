"""Read-only CloudWatch cost/throughput evidence for a completed load-test result."""
import argparse
from datetime import datetime, timedelta, timezone
import json
from pathlib import Path
import subprocess


DDB_METRICS = ("ConsumedReadCapacityUnits", "ConsumedWriteCapacityUnits",
               "ReadThrottleEvents", "WriteThrottleEvents")


def default_stacks(env, mode):
    names = ["order", "session", "commerce-catalog", "user"]
    if mode == "cost-optimizer":
        names.insert(0, "order-cost-optimizer")
    elif mode == "best-practice":
        names.insert(0, "order-best-practice")
    return [f"memeowhub-{name}-{env}" for name in names]


def aws_reader(region, profile):
    common = ["--region", region, "--no-cli-pager", "--output", "json",
              "--cli-connect-timeout", "5", "--cli-read-timeout", "30"]
    if profile:
        common += ["--profile", profile]

    def aws(*arguments):
        process = subprocess.run(["aws", *arguments, *common], capture_output=True,
                                 text=True, encoding="utf-8")
        if process.returncode:
            raise RuntimeError(f"AWS read failed: {' '.join(arguments[:2])}: {process.stderr.strip()}")
        return json.loads(process.stdout)

    return aws


def fifo_snapshot(aws, mapping_uuid):
    mapping = aws("lambda", "get-event-source-mapping", "--uuid", mapping_uuid)
    source = mapping["EventSourceArn"]
    if ":sqs:" not in source or not source.endswith(".fifo"):
        raise ValueError("Expected a FIFO SQS event source mapping.")

    def queue_attributes(arn):
        _, _, _, _, owner, name = arn.split(":", 5)
        url = aws("sqs", "get-queue-url", "--queue-name", name,
                  "--queue-owner-aws-account-id", owner)["QueueUrl"]
        return aws("sqs", "get-queue-attributes", "--queue-url", url, "--attribute-names",
                   "ApproximateNumberOfMessages", "ApproximateNumberOfMessagesNotVisible",
                   "ApproximateNumberOfMessagesDelayed", "RedrivePolicy")["Attributes"]

    queue = queue_attributes(source)
    dlq_arn = json.loads(queue.get("RedrivePolicy", "{}")).get("deadLetterTargetArn")
    return {
        "capturedAtUtc": datetime.now(timezone.utc).isoformat(),
        "uuid": mapping["UUID"],
        "eventSourceArn": source,
        "functionArn": mapping["FunctionArn"],
        "state": mapping["State"],
        "batchSize": mapping["BatchSize"],
        "maximumConcurrency": mapping.get("ScalingConfig", {}).get("MaximumConcurrency"),
        "batchWindowSeconds": mapping.get("MaximumBatchingWindowInSeconds"),
        "lastModified": mapping.get("LastModified"),
        "queue": queue,
        "dlqArn": dlq_arn,
        "dlq": queue_attributes(dlq_arn) if dlq_arn else None,
    }


def provisioned_usage(entry):
    result = {}
    capacity = entry.get("provisionedThroughput") or {}
    for operation in ("Read", "Write"):
        limit = capacity.get(f"{operation}CapacityUnits")
        series = entry["metrics"].get(f"Consumed{operation}CapacityUnits", {})
        values = [point["Sum"] for point in series.get("datapoints", []) if "Sum" in point]
        result[f"peakMinute{operation}Percent"] = max(values) / (60 * limit) * 100 if values and limit else None
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--result", required=True)
    parser.add_argument("--output", required=True)
    parser.add_argument("--region", default="ap-northeast-2")
    parser.add_argument("--profile", default="")
    parser.add_argument("--env", choices=("dev", "prod"), default="dev")
    parser.add_argument("--stacks", nargs="+")
    parser.add_argument("--mode", choices=("general", "cost-optimizer", "best-practice"),
                        default="cost-optimizer")
    args = parser.parse_args()
    output = Path(args.output)
    if output.exists():
        parser.error("Choose a new output file; existing evidence is never overwritten.")
    report = json.loads(Path(args.result).read_text(encoding="utf-8-sig"))
    start = datetime.fromisoformat(report["startedAtUtc"]).astimezone(timezone.utc).replace(second=0, microsecond=0)
    end = datetime.fromisoformat(report["lastSavedAtUtc"]).astimezone(timezone.utc).replace(second=0, microsecond=0) + timedelta(minutes=1)
    aws = aws_reader(args.region, args.profile)
    evidence = {"capturedAtUtc": datetime.now(timezone.utc).isoformat(), "windowStartUtc": start.isoformat(), "windowEndUtc": end.isoformat(),
                "resources": [], "errors": [], "totalCostUsd": None,
                "notes": "60-second aligned CloudWatch window can include shared traffic and baseline jobs. Missing datapoints are unknown, not zero. Usage percentages use provisioned capacity at capture. SQS deletes can include repeated deletes and are not verified orders. Duration is not billed duration. Retained storage, logs, KMS and other charges require billing evidence. This report is not a complete USD cost estimate."}

    def metric(namespace, name, dimension, resource, statistic="Sum", extra_dimensions=()):
        statistic_args = ("--extended-statistics", statistic) if statistic == "p95" else ("--statistics", statistic)
        response = aws("cloudwatch", "get-metric-statistics", "--namespace", namespace,
                       "--metric-name", name, "--dimensions", f"Name={dimension},Value={resource}", *extra_dimensions,
                       "--start-time", start.isoformat(), "--end-time", end.isoformat(),
                       "--period", "60", *statistic_args)
        points = response.get("Datapoints", [])
        values = [point.get("ExtendedStatistics", {}).get(statistic) if statistic == "p95"
                  else point.get(statistic) for point in points]
        values = [value for value in values if value is not None]
        if statistic == "p95":
            return {"datapoints": points, "maxPeriodP95": max(values, default=None)}
        return {"datapoints": points, "aggregate": (
            sum(values) if statistic == "Sum" else max(values)) if values else None}

    stacks = args.stacks or default_stacks(args.env, args.mode)
    seen = set()
    for stack in stacks:
        try:
            resources = aws("cloudformation", "list-stack-resources", "--stack-name", stack)["StackResourceSummaries"]
        except (RuntimeError, KeyError, ValueError, OSError) as failure:
            evidence["errors"].append({"stack": stack, "error": str(failure)})
            continue
        for resource in resources:
            kind, identity = resource["ResourceType"], resource.get("PhysicalResourceId")
            if not identity or (kind, identity) in seen:
                continue
            seen.add((kind, identity))
            specs = []
            if kind == "AWS::DynamoDB::Table":
                specs = [("AWS/DynamoDB", name, "TableName", "Sum") for name in DDB_METRICS]
            elif kind == "AWS::Lambda::Function":
                specs = [("AWS/Lambda", name, "FunctionName", "Sum") for name in ("Invocations", "Duration", "Errors", "Throttles")]
                specs += [("AWS/Lambda", "ConcurrentExecutions", "FunctionName", "Maximum"),
                          ("AWS/Lambda", "Duration", "FunctionName", "p95")]
            elif kind == "AWS::SQS::Queue":
                identity = identity.rsplit("/", 1)[-1]
                specs = [("AWS/SQS", name, "QueueName", "Maximum") for name in
                         ("ApproximateAgeOfOldestMessage", "ApproximateNumberOfMessagesVisible", "ApproximateNumberOfMessagesNotVisible")]
                if identity.endswith(".fifo"):
                    specs.append(("AWS/SQS", "ApproximateNumberOfGroupsWithInflightMessages", "QueueName", "Maximum"))
                specs += [("AWS/SQS", name, "QueueName", "Sum") for name in ("NumberOfMessagesSent", "NumberOfMessagesReceived", "NumberOfMessagesDeleted")]
            if not specs:
                continue
            entry = {"stack": stack, "logicalId": resource["LogicalResourceId"], "type": kind, "name": identity, "metrics": {}}
            evidence["resources"].append(entry)
            try:
                if kind == "AWS::DynamoDB::Table":
                    config = aws("dynamodb", "describe-table", "--table-name", identity)["Table"]
                    entry["billingMode"] = config.get("BillingModeSummary", {}).get("BillingMode", "PROVISIONED")
                    entry["provisionedThroughput"] = config.get("ProvisionedThroughput")
                    entry["indexes"] = []
                    for index in config.get("GlobalSecondaryIndexes", []):
                        values = {"name": index["IndexName"], "provisionedThroughput": index.get("ProvisionedThroughput"), "metrics": {}}
                        entry["indexes"].append(values)
                        for name in DDB_METRICS:
                            try:
                                values["metrics"][name] = metric(
                                    "AWS/DynamoDB", name, "TableName", identity,
                                    extra_dimensions=(f"Name=GlobalSecondaryIndexName,Value={values['name']}",))
                            except (RuntimeError, ValueError, OSError) as failure:
                                evidence["errors"].append({"resource": identity, "index": values["name"],
                                                           "metric": name, "error": str(failure)})
                        if entry["billingMode"] == "PROVISIONED":
                            values["provisionedUsageAtCapture"] = provisioned_usage(values)
                elif kind == "AWS::Lambda::Function":
                    entry["configuration"] = aws("lambda", "get-function-configuration", "--function-name", identity,
                        "--query", "{MemorySize:MemorySize,Timeout:Timeout,Runtime:Runtime,Architectures:Architectures}")
                    entry["eventSourceMappings"] = aws("lambda", "list-event-source-mappings", "--function-name", identity,
                        "--query", "EventSourceMappings[].{State:State,BatchSize:BatchSize,BatchWindowSeconds:MaximumBatchingWindowInSeconds,UUID:UUID,ScalingConfig:ScalingConfig,EventSourceArn:EventSourceArn,FunctionArn:FunctionArn}")
                elif kind == "AWS::SQS::Queue":
                    entry["queueAtCapture"] = aws("sqs", "get-queue-attributes", "--queue-url", resource["PhysicalResourceId"],
                        "--attribute-names", "ApproximateNumberOfMessages", "ApproximateNumberOfMessagesNotVisible", "ApproximateNumberOfMessagesDelayed")
                    entry["queueAfter"] = entry["queueAtCapture"]
            except (RuntimeError, KeyError, ValueError, OSError) as failure:
                evidence["errors"].append({"resource": identity, "error": str(failure)})
            for namespace, name, dimension, statistic in specs:
                try:
                    entry["metrics"][name if statistic != "p95" else f"{name}P95"] = metric(
                        namespace, name, dimension, identity, statistic)
                except (RuntimeError, KeyError, ValueError, OSError) as failure:
                    evidence["errors"].append({"resource": identity, "metric": name, "error": str(failure)})
            if entry.get("billingMode") == "PROVISIONED":
                entry["provisionedUsageAtCapture"] = provisioned_usage(entry)
            if kind == "AWS::SQS::Queue":
                deleted = entry["metrics"].get("NumberOfMessagesDeleted", {})
                entry["peakMinuteDeletesPerSecond"] = max(
                    (point["Sum"] / 60 for point in deleted.get("datapoints", []) if "Sum" in point),
                    default=None)
    output.write_text(json.dumps(evidence, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Saved read-only evidence: {output}; total USD cost requires billing/pricing reconciliation.")


if __name__ == "__main__":
    main()
