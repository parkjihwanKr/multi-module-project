# Meme snapshot operations

DynamoDB is the source of truth. Scheduler invokes the snapshot Lambda on a weekly schedule. The DDB adapter queries every page of the existing `gsi_status_updatedAt` index with `status = ACTIVE`. The infra service owns S3 publication, JSON serialization, and the injected Clock. It creates the port-owned `MemeCatalogPayload` with an explicit generatedAt value and publishes only public fields after the complete query and serialization succeed. S3 versioning retains previous objects.

The job needs all active memes, not every record in the table. Querying the existing status index avoids reading unrelated statuses. GSI reads are eventually consistent and do not provide a point-in-time view across pages; concurrent changes or index propagation delays may only appear on the next run. Query still reads all matching items and can throttle the index as the active catalog grows. PAGE_SIZE bounds each request, not total read capacity or total memory. A full Scan would be appropriate only for an explicitly designed offline export of the entire table; this job has an indexed access pattern and does not need it.

## Deployment and initialization

1. Build and deploy the meme Lambda artifact and CloudFormation stack. Set `SnapshotAlarmTopicArn` to an SNS topic and confirm its subscriptions. Without it, alarms exist but do not send notifications.
2. Invoke the function named in `MemeSnapshotFunctionName` once with an empty JSON event. Check `MemeSnapshotUrl`. Before this initial invocation, the frontend falls back to the API.
3. The frontend deployment workflow reads `MemeSnapshotUrl` from the stack named by the `MEME_STACK_NAME` repository variable (default `memeowhub-meme-dev`). Configure the correct stack for each environment. For local development set `VITE_MEME_SNAPSHOT_URL`.
4. Monitor the queue in `MemeSnapshotFailureQueueUrl` and the Lambda Errors alarm. The queue receives Scheduler delivery failures and exhausted Lambda asynchronous failures. Fix the cause, invoke the function again, and process the queue messages.

The frontend falls back to the API for an invalid or more than eight-day-old snapshot. Changes can take one week plus the five-minute CDN cache to appear. Management and detail continue to use the API. Meme emoji creation checks current eligibility in DynamoDB; this check and the subsequent write are not a single transaction, so a concurrent eligibility change can still race with creation.
