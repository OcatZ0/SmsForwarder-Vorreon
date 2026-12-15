namespace SmsRelay.Services.Interfaces;

public interface IGatewayService
{
    /// <summary>Sends a WhatsApp text through the Baileys gateway and returns its HTTP status, 503 when the gateway cannot be reached, or 504 when it did not answer in time.</summary>
    Task<int> SendAsync(string phone, string message, CancellationToken ct);
}
