# Read and update the existing Payment and Entitlement stack capacity for Best Practice traffic.

function Read-BurstPurchaseResource {
  param($Stack, [string]$LogicalId, [string]$ExpectedType)
  $resource = ((Invoke-BurstAws @('cloudformation', 'describe-stack-resource', '--stack-name', $Stack.StackId,
    '--logical-resource-id', $LogicalId, '--output', 'json')) -join "`n" | ConvertFrom-Json).StackResourceDetail
  if ($resource.ResourceType -ne $ExpectedType -or -not $resource.PhysicalResourceId) {
    throw "Missing $ExpectedType resource $LogicalId on $($Stack.StackName)."
  }
  return [string]$resource.PhysicalResourceId
}

function Read-BurstPurchaseMapping {
  param($Stack, [string]$LogicalId)
  $id = Read-BurstPurchaseResource $Stack $LogicalId 'AWS::Lambda::EventSourceMapping'
  $mapping = (Invoke-BurstAws @('lambda', 'get-event-source-mapping', '--uuid', $id,
    '--output', 'json')) -join "`n" | ConvertFrom-Json
  if ($mapping.State -ne 'Enabled') { throw "$LogicalId is not enabled on $($Stack.StackName)." }
  return $mapping
}

function Get-BurstPurchasePlan {
  param([string]$PaymentStackName, [string]$EntitlementStackName, $OrderStack, [int]$Consumers)
  $payment = Read-BurstStack $PaymentStackName
  $entitlement = Read-BurstStack $EntitlementStackName
  $primary = Read-BurstPurchaseResource $payment 'PaymentsTable' 'AWS::DynamoDB::Table'
  $outbox = Read-BurstPurchaseResource $payment 'PaymentsOutboxTable' 'AWS::DynamoDB::Table'
  $retry = Read-BurstPurchaseResource $payment 'PaymentRetryTable' 'AWS::DynamoDB::Table'
  $ownership = Read-BurstPurchaseResource $entitlement 'EmojiItemEntitlementTable' 'AWS::DynamoDB::Table'
  $paymentPlan = @(Get-BurstCapacityPlan -Stack $payment -TableNames @($primary, $outbox, $retry) -TargetMode 'PAY_PER_REQUEST')
  $entitlementPlan = @(Get-BurstCapacityPlan -Stack $entitlement -TableNames @($ownership) -TargetMode 'PAY_PER_REQUEST')

  $stream = Read-BurstPurchaseMapping $payment 'PaymentOutboxStreamEventSourceMapping'
  $consumer = Read-BurstPurchaseMapping $payment 'PaymentOutboxConsumerEventSourceMapping'
  if ($stream.EventSourceArn -ne (Get-BurstOutput $payment 'PaymentsOutboxTableStreamArn') -or
      $consumer.EventSourceArn -ne (Get-BurstOutput $payment 'PaymentOutboxQueueArn')) {
    throw 'The Payment Outbox mappings must use this stack''s stream and queue.'
  }
  $streamBatch = [Math]::Max(10, [int]$stream.BatchSize)
  $consumerCap = if ($consumer.PSObject.Properties['ScalingConfig'] -and $consumer.ScalingConfig -and
      $consumer.ScalingConfig.PSObject.Properties['MaximumConcurrency']) { [int]$consumer.ScalingConfig.MaximumConcurrency }
  $targetCap = if ($null -ne $consumerCap) { [Math]::Max($Consumers, $consumerCap) }

  $confirmName = Get-BurstOutput $payment 'ConfirmOrderPaymentFnV2Name'
  $confirm = (Invoke-BurstAws @('lambda', 'get-function-configuration', '--function-name', $confirmName,
    '--qualifier', 'live', '--query', '{Handler:Handler,Orders:Environment.Variables.ORDER_TABLE_NAME,Payments:Environment.Variables.PAYMENT_TABLE_NAME,Retry:Environment.Variables.PAYMENT_RETRY_TABLE,Outbox:Environment.Variables.PAYMENT_OUTBOX_TABLE_NAME}',
    '--output', 'json')) -join "`n" | ConvertFrom-Json
  $worker = (Invoke-BurstAws @('lambda', 'get-function-configuration', '--function-name', $consumer.FunctionArn,
    '--query', '{Handler:Handler,Orders:Environment.Variables.ORDER_TABLE_NAME,Entitlement:Environment.Variables.EMOJI_ITEM_ENTITLEMENT_TABLE,Outbox:Environment.Variables.PAYMENT_OUTBOX_TABLE_NAME}',
    '--output', 'json')) -join "`n" | ConvertFrom-Json
  $orders = Get-BurstOutput $OrderStack 'OrdersTableName'
  if ($confirm.Handler -notlike '*.ConfirmPaymentHandlerV2::handleRequest' -or $confirm.Orders -ne $orders -or
      $confirm.Payments -ne $primary -or $confirm.Retry -ne $retry -or $confirm.Outbox -ne $outbox -or
      $worker.Handler -notlike '*.PaymentOutboxConsumerHandler::handleRequest' -or
      $worker.Orders -ne $orders -or $worker.Outbox -ne $outbox -or $worker.Entitlement -ne $ownership) {
    throw 'The General Payment approval and Outbox consumer must use the Best Practice shared Orders, Payment Outbox and Emoji Item Entitlement tables.'
  }

  $plan = @(
    $paymentPlan
    $entitlementPlan
    [pscustomobject]@{ Stack = $payment.StackName; Resource = 'Payment outbox stream batch'
      Current = $stream.BatchSize; Planned = $streamBatch }
    [pscustomobject]@{ Stack = $payment.StackName; Resource = 'Payment outbox SQS consumers'
      Current = $(if ($null -eq $consumerCap) { 'Uncapped' } else { $consumerCap })
      Planned = $(if ($null -eq $targetCap) { 'Uncapped' } else { $targetCap }) }
  )
  return [pscustomobject]@{
    Plan = $plan; PaymentStack = $payment; EntitlementStack = $entitlement
    PaymentNeedsUpdate = [bool]($streamBatch -ne $stream.BatchSize -or $targetCap -ne $consumerCap -or
      @($paymentPlan | Where-Object Current -ne 'PAY_PER_REQUEST').Count)
    EntitlementNeedsUpdate = [bool]@($entitlementPlan | Where-Object Current -ne 'PAY_PER_REQUEST').Count
    StreamBatchOverride = $(if ($streamBatch -ne $stream.BatchSize) { $streamBatch })
    ConsumerOverride = $(if ($targetCap -ne $consumerCap) { $targetCap })
  }
}

function Sync-BurstLiveTableCapacity {
  param($Stack, [string[]]$TableIds, $AppliedStacks, $RollbackJournal)
  foreach ($id in $TableIds) {
    $table = Read-BurstCapacityTable $Stack $id
    if ((Get-BurstTableMode $table) -eq 'PAY_PER_REQUEST') { continue }

    # The approved CloudFormation template already targets on-demand. A normal change set can
    # leave an out-of-band billing change untouched when that property is unchanged in the template.
    $snapshot = @{
      LogicalId = $id; TableName = $table.TableName; TableId = $table.TableId
      Throughput = Get-BurstProvisionedCapacity $table
      Indexes = @(foreach ($index in (Get-BurstTableIndexes $table)) {
        @{ IndexName = $index.IndexName; Throughput = Get-BurstProvisionedCapacity $index }
      })
    }
    $backup = [IO.Path]::Combine([IO.Path]::GetTempPath(), "burst-live-capacity-$([guid]::NewGuid().ToString('N')).json")
    $entry = @{
      Name = $Stack.StackName; StackId = $Stack.StackId; Completed = $false
      Template = ''; TemplateBucket = ''; Overrides = @{}; AllowOrderCapacityDependencies = $false
      CapacityBackup = $backup; LiveTableCapacity = $snapshot
    }
    [IO.File]::WriteAllText($backup, (ConvertTo-Json -InputObject $entry -Depth 10), [Text.UTF8Encoding]::new($false))
    $RollbackJournal.Add($entry)
    Write-Host "[$($Stack.StackName)] Reconciling live billing mode on $($table.TableName). Original capacity: $backup"
    Invoke-BurstAws @('dynamodb', 'update-table', '--table-name', $table.TableName, '--billing-mode', 'PAY_PER_REQUEST') | Out-Null
    Invoke-BurstAws @('dynamodb', 'wait', 'table-exists', '--table-name', $table.TableName) | Out-Null
    $updated = Read-BurstCapacityTable $Stack $id
    if ($updated.TableId -ne $snapshot.TableId -or (Get-BurstTableMode $updated) -ne 'PAY_PER_REQUEST') {
      throw "Could not verify on-demand capacity on $($table.TableName)."
    }
    $entry.Completed = $true
    if (-not $AppliedStacks.Contains($Stack.StackName)) { $AppliedStacks.Add($Stack.StackName) }
  }
}

function Deploy-BurstCurrentTableCapacity {
  param($Stack, [string]$Domain, [string[]]$TableIds, [string]$ArtifactBucket, $AppliedStacks, $RollbackJournal)
  $source = [IO.Path]::GetTempFileName()
  $target = [IO.Path]::GetTempFileName()
  try {
    $body = ((Invoke-BurstAws @('cloudformation', 'get-template', '--stack-name', $Stack.StackId,
      '--template-stage', 'Original', '--output', 'json')) -join "`n" | ConvertFrom-Json).TemplateBody
    if ($body -isnot [string]) { $body = ConvertTo-Json -InputObject $body -Depth 100 }
    [IO.File]::WriteAllText($source, $body, [Text.UTF8Encoding]::new($false))
    $arguments = @($Domain, $source, $target)
    foreach ($id in $TableIds) { $arguments += @('--table', $id) }
    & python "$projectRoot/scripts/burst-cost-optimizer-emoji-item/purchase-capacity-template.py" @arguments
    if ($LASTEXITCODE -ne 0) { throw "Failed to prepare the capacity template for $($Stack.StackName)." }
    Deploy-BurstStack -Name $Stack.StackName -ExistingStack $Stack -Template $target -TemplateBucket $ArtifactBucket `
      -Overrides @{} -AppliedStacks $AppliedStacks -RollbackJournal $RollbackJournal -CapacityTableLogicalIds $TableIds `
      -AllowOrderCapacityDependencies:($Domain -eq 'order')
    Sync-BurstLiveTableCapacity $Stack $TableIds $AppliedStacks $RollbackJournal
  } finally {
    Remove-Item -LiteralPath $source, $target -Force -ErrorAction SilentlyContinue
  }
}

function Deploy-BurstPurchaseCapacity {
  param($PurchasePlan, [string]$ArtifactBucket, $AppliedStacks, $RollbackJournal)
  # Prepare the entitlement destination before increasing the rate of Payment Outbox writes.
  foreach ($domain in @('entitlement', 'payment')) {
    $stack = if ($domain -eq 'payment') { $PurchasePlan.PaymentStack } else { $PurchasePlan.EntitlementStack }
    $needsUpdate = if ($domain -eq 'payment') { $PurchasePlan.PaymentNeedsUpdate } else { $PurchasePlan.EntitlementNeedsUpdate }
    if (-not $needsUpdate) { continue }

    $source = [IO.Path]::GetTempFileName()
    $target = [IO.Path]::GetTempFileName()
    try {
      $body = ((Invoke-BurstAws @('cloudformation', 'get-template', '--stack-name', $stack.StackId,
        '--template-stage', 'Original', '--output', 'json')) -join "`n" | ConvertFrom-Json).TemplateBody
      if ($body -isnot [string]) { $body = ConvertTo-Json -InputObject $body -Depth 100 }
      [IO.File]::WriteAllText($source, $body, [Text.UTF8Encoding]::new($false))

      $arguments = @($domain, $source, $target)
      $overrides = @{}
      if ($domain -eq 'payment') {
        if ($null -ne $PurchasePlan.StreamBatchOverride) { $arguments += @('--stream-batch', $PurchasePlan.StreamBatchOverride) }
        if ($null -ne $PurchasePlan.ConsumerOverride) {
          if (@($stack.Parameters | Where-Object ParameterKey -eq 'PaymentOutboxConsumerMaxConcurrency').Count) {
            $overrides.PaymentOutboxConsumerMaxConcurrency = $PurchasePlan.ConsumerOverride
          } else {
            $arguments += @('--consumers', $PurchasePlan.ConsumerOverride)
          }
        }
      }
      & python "$projectRoot/scripts/burst-cost-optimizer-emoji-item/purchase-capacity-template.py" @arguments
      if ($LASTEXITCODE -ne 0) { throw "Failed to prepare the purchase capacity template for $($stack.StackName)." }
      $tableIds = if ($domain -eq 'payment') { @('PaymentsTable', 'PaymentsOutboxTable', 'PaymentRetryTable') }
        else { @('EmojiItemEntitlementTable') }
      Deploy-BurstStack -Name $stack.StackName -ExistingStack $stack -Template $target -TemplateBucket $ArtifactBucket `
        -Overrides $overrides -AppliedStacks $AppliedStacks -RollbackJournal $RollbackJournal `
        -CapacityTableLogicalIds $tableIds -PaymentCapacityMappings:($domain -eq 'payment') `
        -AllowOrderCapacityDependencies:($domain -eq 'payment')
      Sync-BurstLiveTableCapacity $stack $tableIds $AppliedStacks $RollbackJournal
    } finally {
      Remove-Item -LiteralPath $source, $target -Force -ErrorAction SilentlyContinue
    }
  }
}
