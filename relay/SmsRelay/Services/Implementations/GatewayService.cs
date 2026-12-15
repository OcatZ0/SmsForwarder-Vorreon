using System.Net.Http.Json;
using Microsoft.Extensions.Options;
using SmsRelay.Models.Settings;
using SmsRelay.Services.Interfaces;

namespace SmsRelay.Services.Implementations;

public class GatewayService : IGatewayService
{
    private readonly HttpClient _httpClient;
    private readonly GatewaySettings _settings;
    private readonly ILogger<GatewayService> _logger;

    public GatewayService(HttpClient httpClient, IOptions<GatewaySettings> settings, ILogger<GatewayService> logger)
    {
        _httpClient = httpClient;
        _settings = settings.Value;
        _logger = logger;
    }

    public async Task<int> SendAsync(string phone, string message, CancellationToken ct)
    {
        var url = $"{_settings.BaseUrl.TrimEnd('/')}/api/sessions/{Uri.EscapeDataString(_settings.SessionId)}/send";
        using var request = new HttpRequestMessage(HttpMethod.Post, url) { Content = JsonContent.Create(new { phone, message }) };
        request.Headers.Add("x-api-key", _settings.ApiKey);

        try
        {
            using var response = await _httpClient.SendAsync(request, ct);
            return (int)response.StatusCode;
        }
        catch (Exception ex) when (ex is HttpRequestException || (ex is TaskCanceledException && !ct.IsCancellationRequested))
        {
            _logger.LogWarning("Gateway unreachable: {Error}", ex.Message);
            return StatusCodes.Status503ServiceUnavailable;
        }
    }
}
