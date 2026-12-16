# Sonnet 5 model access verification

## Current result

The connection is **not restored**. A direct Bedrock Runtime Converse request in
`ap-northeast-2`, independent of Lambda and Knowledge Bases, still returns:

```text
AccessDeniedException: anthropic.claude-sonnet-5 is not available for this account.
You can explore other available models on Amazon Bedrock.
For additional access options, contact AWS Sales at
https://aws.amazon.com/contact-us/sales-support/
```

## Checks performed

- Model: `anthropic.claude-sonnet-5`.
- `GetFoundationModel`: ACTIVE, with ON_DEMAND and INFERENCE_PROFILE support.
- `GetFoundationModelAvailability`: AUTHORIZED; agreement, entitlement and region
  availability all AVAILABLE.
- `GetUseCaseForModelAccess`: successful; all required fields are present and
  nonempty. Field values were not printed in diagnostics.
- With explicit user approval, the existing first-time-use form was resubmitted
  through `PutUseCaseForModelAccess`, using unchanged field values and UTF-8 JSON
  supplied through `fileb://`. Submission succeeded; the runtime denial persists.
- The returned use-case blob still requires two Base64 decodes to obtain JSON.
  This observation alone does not establish that the stored submission is invalid;
  resubmission did not establish an encoding fix.
- The IAM user's previous error explicitly naming a missing `bedrock:InvokeModel`
  allow is resolved. Direct invocation now produces the account/model availability
  error above.
- The deployed chatbot role allows Retrieve, RetrieveAndGenerate and InvokeModel
  for the configured KB/model. Its model ARN points to the Seoul foundation model.
- An ACTIVE system-defined `global.anthropic.claude-sonnet-5` profile is visible.
  Profile visibility is not evidence that invocation is allowed. No cross-region
  invocation or production model configuration change was made.

## Remaining action

AWS documents additional account-level model access separately from Marketplace
subscription and provider prerequisites. The precise AWS-side reason for this
account's denial is not exposed by the results above. This report does not prove
which additional eligibility requirement or restriction is responsible.

Ask AWS Sales to investigate the account/model availability denial with the
subscription confirmation and the evidence above. Do not recreate the KB,
unsubscribe/resubscribe, or add broad IAM permissions based on this error alone.

Earlier failing Bedrock Runtime request ID:
`1e0ce278-c144-4dcd-909c-c4bd4a3adec3`.

## References

- [Model access and additional account-level access](https://docs.aws.amazon.com/bedrock/latest/userguide/model-access.html)
- [Sonnet 5 endpoints and regional availability](https://docs.aws.amazon.com/bedrock/latest/userguide/model-card-anthropic-claude-sonnet-5.html)
- [GetUseCaseForModelAccess](https://docs.aws.amazon.com/bedrock/latest/APIReference/API_GetUseCaseForModelAccess.html)
- [PutUseCaseForModelAccess](https://docs.aws.amazon.com/bedrock/latest/APIReference/API_PutUseCaseForModelAccess.html)

## Suggested support request

```text
Subject: Sonnet 5 runtime access denied despite completed activation requirements

Region: ap-northeast-2
Model: anthropic.claude-sonnet-5

Marketplace subscription is completed. GetFoundationModelAvailability returns
AUTHORIZED and AVAILABLE for agreement, entitlement and region. The Anthropic
first-time-use form exists and was resubmitted with the same field values.
The IAM user's missing InvokeModel permission has been corrected.

A direct Converse request, independent of Lambda and Knowledge Bases, still
fails with "anthropic.claude-sonnet-5 is not available for this account".
The Bedrock console's response-generation test fails with the same message.

Please investigate any additional account-level model access requirement or
restriction and provide the concrete activation/remediation steps for this
account. Please distinguish this from Marketplace agreement or IAM setup.
```
