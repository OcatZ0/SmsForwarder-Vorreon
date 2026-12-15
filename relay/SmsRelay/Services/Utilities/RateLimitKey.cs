namespace SmsRelay.Services.Utilities;

public static class RateLimitKey
{
    // The phone gets its own bucket so strangers hammering the endpoint cannot starve real forwards.
    public static string For(HttpContext context, string? expectedToken) =>
        TokenValidator.IsValid(context.Request.Headers.Authorization, expectedToken)
            ? "device"
            : $"ip:{context.Connection.RemoteIpAddress}";
}
