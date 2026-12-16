# Shared deployment helpers. Dot-source from the entry scripts only.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$projectRoot = [IO.Path]::GetFullPath("$PSScriptRoot/../..")
$env:AWS_CLI_FILE_ENCODING = 'UTF-8'
$env:AWS_CLI_AUTO_PROMPT = 'off'
$awsArguments = @('--region', $Region, '--no-cli-pager')
if ($Profile) { $awsArguments += @('--profile', $Profile) }

function Invoke-BurstAws {
  param([Parameter(Mandatory)][string[]]$Arguments)
  $result = & aws @awsArguments @Arguments
  if ($LASTEXITCODE -ne 0) { throw "AWS CLI failed: $($Arguments[0]) $($Arguments[1])" }
  return $result
}

function Read-BurstStack {
  param([string]$Name)
  $json = Invoke-BurstAws @('cloudformation', 'describe-stacks', '--stack-name', $Name, '--output', 'json')
  $stack = (($json -join "`n") | ConvertFrom-Json).Stacks[0]
  if ($stack.StackStatus -notin @('CREATE_COMPLETE', 'UPDATE_COMPLETE', 'UPDATE_ROLLBACK_COMPLETE', 'IMPORT_COMPLETE')) {
    throw "Stack is not deployable: $Name / $($stack.StackStatus)"
  }
  $environmentParameter = @($stack.Parameters | Where-Object ParameterKey -eq 'DeployEnv')
  if ($environmentParameter.Count -ne 1 -or $environmentParameter[0].ParameterValue -ne $DeployEnv) {
    throw "Stack environment does not match DeployEnv: $Name"
  }
  return $stack
}

function Assert-BurstPrerequisiteStacks {
  param([string[]]$Names)
  $json = Invoke-BurstAws @('cloudformation', 'list-stacks', '--output', 'json')
  $summaries = (($json -join "`n") | ConvertFrom-Json).StackSummaries
  $available = @($summaries | Where-Object StackStatus -ne 'DELETE_COMPLETE' | ForEach-Object StackName)
  $missing = @($Names | Where-Object { $available -notcontains $_ })
  if ($missing.Count) {
    $profileLabel = $Profile
    if (-not $profileLabel) { $profileLabel = 'default credential chain' }
    throw "Missing prerequisite stacks in $Region ($profileLabel): $($missing -join ', '). No build or deployment has started. Prepare the shared domain stacks first, or specify their actual stack names. See scripts/burst-cost-optimizer-emoji-item/README.md."
  }
}

function Get-BurstOutput {
  param($Stack, [string]$Key)
  $values = @($Stack.Outputs | Where-Object OutputKey -eq $Key)
  if ($values.Count -ne 1 -or -not $values[0].OutputValue) { throw "Missing stack output: $($Stack.StackName) / $Key" }
  return [string]$values[0].OutputValue
}

function Read-BurstTable {
  param([string]$Name)
  $json = Invoke-BurstAws @('dynamodb', 'describe-table', '--table-name', $Name, '--output', 'json')
  $table = (($json -join "`n") | ConvertFrom-Json).Table
  if ($table.TableStatus -ne 'ACTIVE') { throw "Table is not ACTIVE: $Name" }
  return $table
}

function Assert-BurstTable {
  param([string]$Name)
  Read-BurstTable $Name | Out-Null
}

function Get-BurstTableMode($Table) {
  if ($Table.PSObject.Properties['BillingModeSummary'] -and $Table.BillingModeSummary -and
      $Table.BillingModeSummary.BillingMode -eq 'PAY_PER_REQUEST') { return 'PAY_PER_REQUEST' }
  return 'PROVISIONED'
}

function Read-BurstCapacityTable($Stack, [string]$LogicalId) {
  $resource = ((Invoke-BurstAws @('cloudformation', 'describe-stack-resource', '--stack-name', $Stack.StackId,
    '--logical-resource-id', $LogicalId, '--output', 'json')) -join "`n" | ConvertFrom-Json).StackResourceDetail
  if ($resource.ResourceType -ne 'AWS::DynamoDB::Table' -or -not $resource.PhysicalResourceId) {
    throw "Missing DynamoDB table $LogicalId on $($Stack.StackName)."
  }
  return Read-BurstTable $resource.PhysicalResourceId
}

function Get-BurstProvisionedCapacity($Resource) {
  $throughput = $Resource.ProvisionedThroughput
  if ([long]$throughput.ReadCapacityUnits -lt 1 -or [long]$throughput.WriteCapacityUnits -lt 1) {
    throw 'Could not record the existing provisioned throughput.'
  }
  return @{
    ReadCapacityUnits = [long]$throughput.ReadCapacityUnits
    WriteCapacityUnits = [long]$throughput.WriteCapacityUnits
  }
}

function Get-BurstTableIndexes($Table) {
  if ($Table.PSObject.Properties['GlobalSecondaryIndexes']) { $Table.GlobalSecondaryIndexes }
}

function Test-BurstProvisionedSnapshot($Table, $Capacity) {
  if ($Table.TableId -ne $Capacity.TableId -or (Get-BurstTableMode $Table) -ne 'PROVISIONED') { return $false }
  $throughput = Get-BurstProvisionedCapacity $Table
  if ($throughput.ReadCapacityUnits -ne $Capacity.Throughput.ReadCapacityUnits -or
      $throughput.WriteCapacityUnits -ne $Capacity.Throughput.WriteCapacityUnits) { return $false }
  $indexes = @(Get-BurstTableIndexes $Table)
  if ($indexes.Count -ne @($Capacity.Indexes).Count) { return $false }
  foreach ($saved in $Capacity.Indexes) {
    $index = @($indexes | Where-Object IndexName -CEQ $saved.IndexName)
    if ($index.Count -ne 1) { return $false }
    $throughput = Get-BurstProvisionedCapacity $index[0]
    if ($throughput.ReadCapacityUnits -ne $saved.Throughput.ReadCapacityUnits -or
        $throughput.WriteCapacityUnits -ne $saved.Throughput.WriteCapacityUnits) { return $false }
  }
  return $true
}

function Restore-BurstLiveTableCapacity($Stack, $Capacity) {
  $name = $Capacity.TableName
  Invoke-BurstAws @('dynamodb', 'wait', 'table-exists', '--table-name', $name) | Out-Null
  $table = Read-BurstCapacityTable $Stack $Capacity.LogicalId
  if ($table.TableId -ne $Capacity.TableId -or $table.TableName -ne $name) {
    throw "Table identity changed: $name"
  }
  if (Test-BurstProvisionedSnapshot $table $Capacity) { return }
  $indexNames = @(Get-BurstTableIndexes $table | ForEach-Object IndexName | Sort-Object) -join ','
  $savedNames = @($Capacity.Indexes | ForEach-Object IndexName | Sort-Object) -join ','
  if ($indexNames -cne $savedNames) {
    throw "Index identities changed on $name."
  }
  $updates = @(foreach ($index in $Capacity.Indexes) {
    @{ Update = @{ IndexName = $index.IndexName; ProvisionedThroughput = $index.Throughput } }
  })
  $inputPath = [IO.Path]::GetTempFileName()
  try {
    $request = @{ TableName = $name; BillingMode = 'PROVISIONED'; ProvisionedThroughput = $Capacity.Throughput }
    if ($updates.Count) { $request.GlobalSecondaryIndexUpdates = $updates }
    [IO.File]::WriteAllText($inputPath, (ConvertTo-Json -InputObject $request -Depth 8), [Text.UTF8Encoding]::new($false))
    Invoke-BurstAws @('dynamodb', 'update-table', '--cli-input-json', "file://$inputPath") | Out-Null
    Invoke-BurstAws @('dynamodb', 'wait', 'table-exists', '--table-name', $name) | Out-Null
    if (-not (Test-BurstProvisionedSnapshot (Read-BurstCapacityTable $Stack $Capacity.LogicalId) $Capacity)) {
      throw "Provisioned capacity restore could not be verified: $name."
    }
  } finally {
    Remove-Item -LiteralPath $inputPath -Force
  }
}

function Get-BurstCapacityPlan {
  param($Stack, [string[]]$OutputKeys, [string]$TargetMode, [string[]]$TableNames)
  $names = @($TableNames | Where-Object { $_ })
  $names += @(foreach ($key in $OutputKeys) { Get-BurstOutput $Stack $key })
  foreach ($name in $names) {
    $table = Read-BurstTable $name
    $onDemand = (Get-BurstTableMode $table) -eq 'PAY_PER_REQUEST'
    $resources = @(@{ Name = $name; Resource = $table })
    if ($table.PSObject.Properties['GlobalSecondaryIndexes']) {
      $resources += @(foreach ($index in $table.GlobalSecondaryIndexes) {
        @{ Name = "$name / $($index.IndexName)"; Resource = $index }
      })
    }
    foreach ($item in $resources) {
      $current = 'PAY_PER_REQUEST'
      if (-not $onDemand) {
        $current = 'PROVISIONED'
        if ($item.Resource.PSObject.Properties['ProvisionedThroughput'] -and $item.Resource.ProvisionedThroughput) {
          $throughput = $item.Resource.ProvisionedThroughput
          $current += " $($throughput.ReadCapacityUnits)/$($throughput.WriteCapacityUnits)"
        }
      }
      $planned = $TargetMode
      if ($TargetMode -eq 'PROVISIONED') { $planned += ' 1/1' }
      [pscustomobject]@{ Stack = $Stack.StackName; Resource = $item.Name; Current = $current; Planned = $planned }
    }
  }
}

function Confirm-BurstPlan {
  param([object[]]$Plan, [switch]$CheckOnly)
  Write-Host "Deployment plan: $DeployEnv / $Region (capacity shown as RCU/WCU)"
  $Plan | Format-Table Resource, Current, Planned -GroupBy Stack -Wrap |
    Out-String -Width 120 | Write-Host
  if ($CheckOnly) { return $false }
  while ($true) {
    switch -Regex (Read-Host 'Apply these changes? [Y/N]') {
      '^[Yy]$' { return $true }
      '^[Nn]$' { Write-Host 'Deployment cancelled.'; return $false }
      default { Write-Host 'Enter Y or N.' }
    }
  }
}

function Invoke-BurstBuild {
  param([string[]]$Tasks)
  Push-Location -LiteralPath $projectRoot
  try {
    & "$projectRoot/gradlew.bat" @Tasks --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Gradle build/test failed.' }
  } finally { Pop-Location }
}

function Publish-BurstLayeredLambda {
  param([string]$Path, [string]$Bucket, [string]$Scope, [string]$Name)
  $file = Get-Item -LiteralPath "$projectRoot/$Path" -ErrorAction Stop
  $layer = Get-Item -LiteralPath "$($file.FullName).layer.zip" -ErrorAction Stop
  $key = "snapshots/lambda/burst-cost-optimizer/$Scope/$Name.layered.zip"
  Invoke-BurstAws @('s3', 'cp', $layer.FullName, "s3://$Bucket/$key.layer.zip") | Out-Host
  Invoke-BurstAws @('s3', 'cp', $file.FullName, "s3://$Bucket/$key") | Out-Host
  Invoke-BurstAws @('s3api', 'head-object', '--bucket', $Bucket, '--key', $key) | Out-Null
  return $key
}

function Publish-BurstZip {
  param([string]$Path, [string]$Bucket, [string]$Scope, [string]$Name)
  $file = Get-Item -LiteralPath "$projectRoot/$Path" -ErrorAction Stop
  if ($file.PSIsContainer -or $file.Extension -ne '.zip' -or $file.Length -eq 0) {
    throw "Expected a nonempty Lambda ZIP: $Path"
  }
  $key = "snapshots/lambda/burst-cost-optimizer/$Scope/$Name.zip"
  Invoke-BurstAws @('s3', 'cp', $file.FullName, "s3://$Bucket/$key") | Out-Host
  $head = ((Invoke-BurstAws @('s3api', 'head-object', '--bucket', $Bucket, '--key', $key, '--output', 'json')) -join "`n") | ConvertFrom-Json
  if ([long]$head.ContentLength -ne $file.Length) { throw "Uploaded ZIP size mismatch: $key" }
  Write-Host "Verified ZIP: $key ($($file.Length) bytes)"
  return $key
}

function Test-BurstTemplate {
  param([string]$Template)
  Invoke-BurstAws @('cloudformation', 'validate-template', '--template-body', "file://$Template", '--output', 'json') | Out-Null
}

function Wait-BurstChangeSet {
  param([string]$Name, [string]$ChangeSetId,
    [ValidateRange(0, 3600)][int]$TimeoutSeconds = 300,
    [ValidateRange(0, 60)][int]$PollSeconds = 3)
  $watch = [Diagnostics.Stopwatch]::StartNew()
  while ($true) {
    $json = Invoke-BurstAws @('cloudformation', 'describe-change-set', '--stack-name', $Name,
      '--change-set-name', $ChangeSetId, '--output', 'json', '--cli-connect-timeout', '5', '--cli-read-timeout', '30')
    $change = ($json -join "`n") | ConvertFrom-Json
    Write-Host "[$Name] Change set status: $($change.Status)"
    if ($change.Status -in @('CREATE_COMPLETE', 'FAILED')) { return $change }
    if ($change.Status -notin @('CREATE_PENDING', 'CREATE_IN_PROGRESS')) {
      throw "Unexpected change set status: $($change.Status) / $ChangeSetId"
    }
    if ($watch.Elapsed.TotalSeconds -ge $TimeoutSeconds) {
      throw "Change set wait timed out: $Name / $ChangeSetId. No execution was requested."
    }
    Start-Sleep -Seconds $PollSeconds
  }
}

function Test-BurstOrderCapacityDependency {
  param($Resource, [object[]]$Changes)
  if ($Resource.Replacement -ne 'Conditional') { return $false }
  switch ($Resource.LogicalResourceId) {
    'OrderOutboxStreamEventSourceMapping' {
      $type = 'AWS::Lambda::EventSourceMapping'
      $property = 'EventSourceArn'
      $source = 'OrderOutboxTable'
      $attribute = 'StreamArn'
      $sourceType = 'AWS::DynamoDB::Table'
      $allowedProperties = @('BillingMode', 'ProvisionedThroughput')
    }
    'PaymentOutboxStreamEventSourceMapping' {
      $type = 'AWS::Lambda::EventSourceMapping'
      $property = 'EventSourceArn'
      $source = 'PaymentsOutboxTable'
      $attribute = 'StreamArn'
      $sourceType = 'AWS::DynamoDB::Table'
      $allowedProperties = @('BillingMode', 'ProvisionedThroughput', 'GlobalSecondaryIndexes')
    }
    'PermissionRecoverBurstEmojiItemOrderPublish' {
      $type = 'AWS::Lambda::Permission'
      $property = 'SourceArn'
      $source = 'RecoverBurstEmojiItemOrderPublishRule'
      $attribute = 'Arn'
      $sourceType = 'AWS::Events::Rule'
      $allowedProperties = @('Targets')
    }
    default { return $false }
  }
  if ($Resource.ResourceType -ne $type -or -not $Resource.PSObject.Properties['Details']) { return $false }
  $details = @($Resource.Details)
  if ($Resource.LogicalResourceId -eq 'PaymentOutboxStreamEventSourceMapping') {
    $details = @($details | Where-Object {
      $_.Target.Name -ne 'BatchSize' -or $_.Target.Attribute -ne 'Properties' -or
      $_.Target.RequiresRecreation -ne 'Never'
    })
  }
  if ($details.Count -ne 1) { return $false }
  $detail = $details[0]
  if ($detail.Evaluation -ne 'Dynamic' -or $detail.ChangeSource -ne 'ResourceAttribute' -or
      $detail.CausingEntity -ne "$source.$attribute" -or $detail.Target.Attribute -ne 'Properties' -or
      $detail.Target.Name -ne $property) { return $false }

  $upstream = @($Changes | Where-Object LogicalResourceId -eq $source)
  if ($upstream.Count -ne 1 -or $upstream[0].Action -ne 'Modify' -or $upstream[0].Replacement -ne 'False' -or
      $upstream[0].ResourceType -ne $sourceType -or -not $upstream[0].PSObject.Properties['Details'] -or
      -not $upstream[0].Details) { return $false }
  foreach ($change in $upstream[0].Details) {
    if ($change.Target.Attribute -ne 'Properties' -or $change.Target.Name -notin $allowedProperties -or
        $change.Target.RequiresRecreation -ne 'Never') { return $false }
  }
  return $true
}

function Restore-BurstDeployment {
  param([Collections.Generic.List[object]]$Journal)
  for ($index = $Journal.Count - 1; $index -ge 0; $index--) {
    $entry = $Journal[$index]
    try {
      $stack = Read-BurstStack $entry.Name
      if ($entry.ContainsKey('LiveTableCapacity')) {
        if ($stack.StackId -ne $entry.StackId) { throw "Stack identity changed: $($entry.Name)" }
        Restore-BurstLiveTableCapacity $stack $entry.LiveTableCapacity
        Remove-Item -LiteralPath $entry.CapacityBackup -Force
      } elseif (-not $entry.Completed -and $stack.StackStatus -eq 'UPDATE_ROLLBACK_COMPLETE') {
        Write-Host "[$($entry.Name)] CloudFormation already rolled back the failed update."
      } else {
        Write-Host "[$($entry.Name)] Restoring the configuration from before this deployment."
        Deploy-BurstStack -Name $entry.Name -Template $entry.Template -TemplateBucket $entry.TemplateBucket `
          -ExistingStack $stack -Overrides $entry.Overrides -AllowOrderCapacityDependencies:$entry.AllowOrderCapacityDependencies `
          -AllowBestPracticeLayerRemoval
      }
    } catch {
      Write-Warning "[$($entry.Name)] Automatic restore failed: $($_.Exception.Message)"
      if ($entry.Template) { Write-Warning "[$($entry.Name)] Original template retained at $($entry.Template)" }
      if ($entry.ContainsKey('CapacityBackup')) { Write-Warning "Original live capacity retained at $($entry.CapacityBackup)" }
      continue
    }
    if ($entry.Template) { Remove-Item -LiteralPath $entry.Template -Force -ErrorAction SilentlyContinue }
  }
}

function Assert-BurstCapacityChangeSet {
  param($Change, [string[]]$TableLogicalIds, [switch]$PaymentCapacityMappings, [switch]$OrderCapacityDependency)
  $capacityPath = '^/Properties/(BillingMode|(?:GlobalSecondaryIndexes/\d+/)?ProvisionedThroughput(?:/(?:ReadCapacityUnits|WriteCapacityUnits))?)$'
  if ($Change.Status -ne 'CREATE_COMPLETE' -or $Change.ExecutionStatus -ne 'AVAILABLE' -or -not $Change.Changes) {
    throw 'CloudFormation did not return an available capacity change set with property values.'
  }
  $resources = @($Change.Changes | ForEach-Object { $_.ResourceChange })
  foreach ($resource in $resources) {
    if ($OrderCapacityDependency -and $resource.LogicalResourceId -eq 'OrderOutboxStreamEventSourceMapping' -and
        $resource.Action -eq 'Modify' -and (Test-BurstOrderCapacityDependency $resource $resources)) {
      continue
    }
    if ($PaymentCapacityMappings -and $resource.ResourceType -eq 'AWS::Lambda::EventSourceMapping' -and
        $resource.LogicalResourceId -in @('PaymentOutboxStreamEventSourceMapping', 'PaymentOutboxConsumerEventSourceMapping')) {
      if ($resource.Action -ne 'Modify' -or @($resource.Scope).Count -ne 1 -or
          $resource.Scope[0] -ne 'Properties' -or -not $resource.Details) {
        throw "Change set exceeds the allowed Payment capacity scope: $($resource.LogicalResourceId)."
      }
      if ($resource.Replacement -eq 'Conditional' -and (Test-BurstOrderCapacityDependency $resource $resources)) {
        continue
      }
      $expectedPath = if ($resource.LogicalResourceId -eq 'PaymentOutboxStreamEventSourceMapping') {
        '^/Properties/BatchSize$'
      } else { '^/Properties/ScalingConfig(?:/MaximumConcurrency)?$' }
      foreach ($detail in $resource.Details) {
        if ($resource.Replacement -ne 'False' -or -not $detail.Target.PSObject.Properties['Path'] -or
            $detail.Target.Path -cnotmatch $expectedPath -or $detail.Target.RequiresRecreation -ne 'Never') {
          throw "Change set exceeds the allowed Payment capacity scope: $($resource.LogicalResourceId) / $($detail.Target.Name)."
        }
      }
      continue
    }
    if ($resource.Action -ne 'Modify' -or $resource.ResourceType -ne 'AWS::DynamoDB::Table' -or
        $resource.Replacement -ne 'False' -or $resource.LogicalResourceId -notin $TableLogicalIds -or
        @($resource.Scope).Count -ne 1 -or $resource.Scope[0] -ne 'Properties' -or -not $resource.Details) {
      throw "Change set exceeds the allowed capacity scope: $($resource.LogicalResourceId)."
    }
    foreach ($detail in $resource.Details) {
      if (-not $detail.Target.PSObject.Properties['Path'] -or $detail.Target.Path -cnotmatch $capacityPath -or
          $detail.Target.RequiresRecreation -ne 'Never') {
        throw "Change set exceeds the allowed capacity scope: $($resource.LogicalResourceId) / $($detail.Target.Name)."
      }
    }
  }
}

function Deploy-BurstStack {
  param([string]$Name, [string]$Template = '', [hashtable]$Overrides, $ExistingStack = $null,
    [string]$TemplateBucket = '', [Collections.Generic.List[string]]$AppliedStacks,
    [switch]$AllowOrderCapacityDependencies, [Collections.Generic.List[object]]$RollbackJournal,
    [switch]$AllowBestPracticeLayerRemoval, [string[]]$CapacityTableLogicalIds, [switch]$PaymentCapacityMappings)
  # Existing parameter values, including NoEcho secrets, stay in CloudFormation.
  # New parameters with defaults are omitted, and required ones must be supplied.
  $templateArguments = @()
  if ($Template) {
    if ((Test-Path -LiteralPath $Template) -and (Get-Item -LiteralPath $Template).Length -gt 51200) {
      if (-not $TemplateBucket) { throw 'Large templates require TemplateBucket.' }
      $key = 'cloudformation/burst-cost-optimizer/' + [guid]::NewGuid().ToString('N') + '.yml'
      Invoke-BurstAws @('s3', 'cp', $Template, "s3://$TemplateBucket/$key") | Out-Host
      $templateArguments = @('--template-url', "https://s3.$Region.amazonaws.com/$TemplateBucket/$key")
      Invoke-BurstAws (@('cloudformation', 'validate-template') + $templateArguments) | Out-Null
    } else { $templateArguments = @('--template-body', "file://$Template") }
  }
  $summaryArgs = @('cloudformation', 'get-template-summary', '--output', 'json')
  if ($Template) { $summaryArgs += $templateArguments }
  else { $summaryArgs += @('--stack-name', $Name) }
  $summary = ((Invoke-BurstAws $summaryArgs) -join "`n") | ConvertFrom-Json
  $known = @($summary.Parameters | ForEach-Object ParameterKey)
  foreach ($key in $Overrides.Keys) {
    if ($known -notcontains $key) { throw "Unknown template parameter: $key" }
  }
  $previous = @()
  if ($null -ne $ExistingStack) { $previous = @($ExistingStack.Parameters | ForEach-Object ParameterKey) }
  $artifactBucket = $Overrides['ArtifactBucket']
  foreach ($parameterName in $Overrides.Keys) {
    $artifactKey = [string]$Overrides[$parameterName]
    if ($parameterName -cmatch 'ArtifactKey$' -and $artifactKey.EndsWith('.layered.zip', [StringComparison]::Ordinal)) {
      if (!$artifactBucket -and $ExistingStack) {
        $artifactBucket = $ExistingStack.Parameters | Where-Object ParameterKey -eq 'ArtifactBucket' |
          Select-Object -ExpandProperty ParameterValue
      }
      if (!$artifactBucket) { throw "ArtifactBucket is required for $parameterName." }
      foreach ($key in @($artifactKey, "$artifactKey.layer.zip")) {
        try {
          Invoke-BurstAws @('s3api', 'head-object', '--bucket', $artifactBucket, '--key', $key) | Out-Null
        } catch {
          throw "Cannot read $parameterName artifact at s3://$artifactBucket/$key. CloudFormation deployment was stopped. $($_.Exception.Message)"
        }
      }
    }
  }
  $parameters = @(
    foreach ($definition in $summary.Parameters) {
      $key = $definition.ParameterKey
      if ($Overrides.ContainsKey($key)) { @{ ParameterKey = $key; ParameterValue = [string]$Overrides[$key] } }
      elseif ($previous -contains $key) { @{ ParameterKey = $key; UsePreviousValue = $true } }
      elseif ($null -eq $definition.PSObject.Properties['DefaultValue']) { throw "Missing required parameter: $key" }
    }
  )
  $temporary = [IO.Path]::GetTempPath() + "burst-cost-parameters-$([guid]::NewGuid().ToString('N')).json"
  $changeName = 'cost-optimizer-' + [guid]::NewGuid().ToString('N')
  $snapshot = $null
  $eventStackId = $Name
  try {
    [IO.File]::WriteAllText($temporary, (ConvertTo-Json -InputObject $parameters -Depth 8), [Text.UTF8Encoding]::new($false))
    $changeType = 'CREATE'
    if ($null -ne $ExistingStack) { $changeType = 'UPDATE' }
    $arguments = @('cloudformation', 'create-change-set', '--stack-name', $Name,
      '--change-set-name', $changeName, '--change-set-type', $changeType,
      '--capabilities', 'CAPABILITY_NAMED_IAM', '--parameters', "file://$temporary", '--output', 'json')
    if ($Template) { $arguments += $templateArguments }
    else { $arguments += '--use-previous-template' }
    Write-Host "[$Name] Creating $changeType change set. This does not apply changes yet."
    $created = ((Invoke-BurstAws $arguments) -join "`n") | ConvertFrom-Json
    $eventStackId = $created.StackId
    Write-Host "[$Name] Stack ID: $eventStackId"
    Write-Host "[$Name] Change set ID: $($created.Id)"
    $change = Wait-BurstChangeSet -Name $Name -ChangeSetId $created.Id
    if ($change.Status -eq 'FAILED') {
      if ($change.StatusReason -match "didn't contain changes|No updates are to be performed") {
        Invoke-BurstAws @('cloudformation', 'delete-change-set', '--change-set-name', $created.Id) | Out-Null
        Write-Host "No changes: $Name"
        return
      }
      throw "Change set failed: $($change.StatusReason)"
    }
    if ($change.Status -ne 'CREATE_COMPLETE') { throw "Unexpected change set status: $($change.Status)" }
    if ($null -ne $ExistingStack) {
      if ($CapacityTableLogicalIds) {
        $propertyChanges = Invoke-BurstAws @('cloudformation', 'describe-change-set', '--stack-name', $Name,
          '--change-set-name', $created.Id, '--include-property-values', '--output', 'json',
          '--cli-connect-timeout', '5', '--cli-read-timeout', '30')
        $change = ($propertyChanges -join "`n") | ConvertFrom-Json
        Assert-BurstCapacityChangeSet -Change $change -TableLogicalIds $CapacityTableLogicalIds `
          -PaymentCapacityMappings:$PaymentCapacityMappings -OrderCapacityDependency:$AllowOrderCapacityDependencies
      }
      $resources = @($change.Changes | ForEach-Object { $_.ResourceChange })
      $unsafe = @(foreach ($resource in $resources) {
        if ($resource.Action -eq 'Remove') {
          if ($AllowBestPracticeLayerRemoval -and $resource.ResourceType -eq 'AWS::Lambda::LayerVersion' -and
              $resource.LogicalResourceId -eq 'BestPracticeSdkLayer') { continue }
          $resource; continue
        }
        if ($resource.Action -ne 'Modify' -or $resource.Replacement -eq 'False' -or
            $resource.ResourceType -in @('AWS::Lambda::Version', 'AWS::ApiGatewayV2::Deployment') -or
            ($resource.ResourceType -eq 'AWS::Lambda::LayerVersion' -and $resource.LogicalResourceId -eq 'BestPracticeSdkLayer')) { continue }
        if ($AllowOrderCapacityDependencies -and (Test-BurstOrderCapacityDependency $resource $resources)) {
          Write-Host "[$Name] Verified conditional dependency: $($resource.LogicalResourceId)"
          continue
        }
        $resource
      })
      if ($unsafe.Count) {
        $unsafe | Format-Table Action, LogicalResourceId, ResourceType, Replacement -AutoSize -Wrap | Out-Host
        throw "Removal or possible replacement detected. Review change set: $($created.Id)"
      }
    }
    if ($null -ne $RollbackJournal -and $null -ne $ExistingStack) {
      $restoreOverrides = @{}
      foreach ($parameter in $ExistingStack.Parameters) {
        $key = $parameter.ParameterKey
        if ($Overrides.ContainsKey($key) -or $known -notcontains $key) {
          if ($parameter.ParameterValue -match '^\*{4,}$') {
            throw "Cannot capture the previous value of masked parameter '$key' for $Name."
          }
          $restoreOverrides[$key] = $parameter.ParameterValue
        }
      }
      $originalTemplate = ''
      if ($Template) {
        $original = ((Invoke-BurstAws @('cloudformation', 'get-template', '--stack-name', $Name,
          '--template-stage', 'Original', '--output', 'json')) -join "`n") | ConvertFrom-Json
        $body = $original.TemplateBody
        if ($body -isnot [string]) { $body = ConvertTo-Json -InputObject $body -Depth 100 }
        if ([string]::IsNullOrWhiteSpace($body)) { throw "Could not capture the original template for $Name." }
        $originalTemplate = [IO.Path]::Combine([IO.Path]::GetTempPath(), "burst-original-$([guid]::NewGuid().ToString('N')).yml")
        [IO.File]::WriteAllText($originalTemplate, $body, [Text.UTF8Encoding]::new($false))
      }
      $snapshot = @{
        Name = $Name; Template = $originalTemplate; TemplateBucket = $TemplateBucket
        StackId = $(if ($ExistingStack.PSObject.Properties['StackId']) { $ExistingStack.StackId })
        Overrides = $restoreOverrides; AllowOrderCapacityDependencies = $AllowOrderCapacityDependencies
        Completed = $false
      }
    }
    Write-Host "[$Name] Executing change set."
    Invoke-BurstAws @('cloudformation', 'execute-change-set', '--change-set-name', $created.Id) | Out-Host
    if ($null -ne $snapshot) { $RollbackJournal.Add($snapshot) }
    $waiter = 'stack-create-complete'
    if ($null -ne $ExistingStack) { $waiter = 'stack-update-complete' }
    Write-Host "[$Name] Waiting for stack deployment to complete."
    Invoke-BurstAws @('cloudformation', 'wait', $waiter, '--stack-name', $Name) | Out-Null
    if ($null -ne $snapshot) { $snapshot.Completed = $true }
    if ($null -ne $AppliedStacks) { $AppliedStacks.Add($Name) }
    Write-Host "[$Name] Deployment completed."
    Invoke-BurstAws @('cloudformation', 'describe-stacks', '--stack-name', $Name, '--query', 'Stacks[0].Outputs', '--output', 'table') | Out-Host
  } catch {
    $failure = $_
    try {
      Invoke-BurstAws @('cloudformation', 'describe-stack-events', '--stack-name', $eventStackId,
        '--query', "reverse(StackEvents[?contains(ResourceStatus, 'FAILED')]).{Timestamp:Timestamp,Resource:LogicalResourceId,Status:ResourceStatus,Reason:ResourceStatusReason}",
        '--output', 'json') | Out-Host
    } catch { Write-Warning 'Could not read failure events.' }
    throw $failure
  } finally {
    if (Test-Path -LiteralPath $temporary) { Remove-Item -LiteralPath $temporary -Force }
    if ($null -ne $snapshot -and $snapshot.Template -and -not $RollbackJournal.Contains($snapshot)) {
      Remove-Item -LiteralPath $snapshot.Template -Force -ErrorAction SilentlyContinue
    }
  }
}
