 param(

    [Parameter(Mandatory = $true)]
    [string]$ServiceId,

    [Parameter(Mandatory = $true)]
    [string]$StylistId,

    [Parameter(Mandatory = $true)]
    [string]$StartTimeA,

    [string]$StartTimeB = "",

    [string]$BaseUrl = "http://localhost:8080/api"
)

if ([string]::IsNullOrWhiteSpace($StartTimeB)) {

    $StartTimeB = $StartTimeA
}

$bodyA = @{

    customerName = "Concurrency Test A"

    customerPhone = "9999999991"

    customerEmail = "testa@example.com"

    serviceId = $ServiceId

    stylistId = $StylistId

    startTime = $StartTimeA

    notes = "Concurrent request A"

} | ConvertTo-Json -Compress

$bodyB = @{

    customerName = "Concurrency Test B"

    customerPhone = "9999999992"

    customerEmail = "testb@example.com"

    serviceId = $ServiceId

    stylistId = $StylistId

    startTime = $StartTimeB

    notes = "Concurrent request B"

} | ConvertTo-Json -Compress

$sendRequest = {

    param(
        $url,
        $body,
        $customer,
        $releaseTime
    )

    while (
        [DateTime]::UtcNow -lt $releaseTime
    ) {

        Start-Sleep -Milliseconds 10
    }

    try {

        $response = Invoke-WebRequest `
            -Method Post `
            -Uri $url `
            -ContentType "application/json" `
            -Body $body `
            -UseBasicParsing `
            -TimeoutSec 30

        [PSCustomObject]@{

            Customer = $customer

            Status = [int]$response.StatusCode

            Response = $response.Content
        }

    } catch {

        $status = 0

        if ($_.Exception.Response) {

            $status = [int](
                $_.Exception.Response.StatusCode
            )
        }

        [PSCustomObject]@{

            Customer = $customer

            Status = $status

            Response = $_.ErrorDetails.Message
        }
    }
}

$url = "$BaseUrl/appointments"

$releaseTime = [DateTime]::UtcNow.AddSeconds(5)

$jobA = Start-Job `
    -ScriptBlock $sendRequest `
    -ArgumentList @(
        $url,
        $bodyA,
        "Customer A",
        $releaseTime
    )

$jobB = Start-Job `
    -ScriptBlock $sendRequest `
    -ArgumentList @(
        $url,
        $bodyB,
        "Customer B",
        $releaseTime
    )

$jobs = @($jobA, $jobB)

$jobs | Wait-Job | Out-Null

$results = @(
    $jobs | Receive-Job
)

$results |
    Select-Object Customer, Status |
    Format-Table

foreach ($result in $results) {

    Write-Host "`n$($result.Customer)"

    Write-Host $result.Response
}

$jobs | Remove-Job

$successCount = @(
    $results |
        Where-Object {
            $_.Status -eq 201
        }
).Count

$conflictCount = @(
    $results |
        Where-Object {
            $_.Status -eq 409
        }
).Count

if (
    $successCount -eq 1 -and
    $conflictCount -eq 1
) {

    Write-Host `
        "`nPASS: Exactly one booking succeeded." `
        -ForegroundColor Green

} else {

    Write-Host `
        "`nFAIL: Expected one 201 and one 409." `
        -ForegroundColor Red

    exit 1
}