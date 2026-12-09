message = "What is the current price of a haircut?"
>> } | ConvertTo-Json
>> 
>> $response = Invoke-RestMethod `
>>     -Method Post `
>>     -Uri "$baseUrl/ai/test-tools" `
>>     -ContentType "application/json" `
>>     -Body $body `
>>     -TimeoutSec 180
>> 
PS C:\Projects\glow-studio-ai> $response | ConvertTo-Json -Depth 20
{
    "reply":  "The current price for a haircut at Glow Studio is â¹550, and it takes about 45 minutes. Would you like to check available slots for a haircut?",
    "executedTools":  [
                          "get_services"
                      ]
}
PS C:\Projects\glow-studio-ai> $response | ConvertTo-Json -Depth 20
{
    "reply":  "The current price for a haircut at Glow Studio is â¹550, and it takes about 45 minutes. Would you like to check available slots for a haircut?",
    "executedTools":  [
                          "get_services"
                      ]
}