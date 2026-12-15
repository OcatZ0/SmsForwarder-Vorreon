namespace SmsRelay.Services.Interfaces;

public interface IGatewayService
{
    /// <summary>Sends a WhatsApp text through the Baileys gateway and returns its HTTP status, or 503 when the gateway cannot be reached.</summary>
    Task<int> SendAsync(string phone, string message, CancellationToken ct);
}
