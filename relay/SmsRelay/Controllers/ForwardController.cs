using System.Text.RegularExpressions;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.RateLimiting;
using Microsoft.Extensions.Options;
using SmsRelay.Models.DTOs;
using SmsRelay.Models.Settings;
using SmsRelay.Services.Interfaces;
using SmsRelay.Services.Utilities;

namespace SmsRelay.Controllers;

[ApiController]
public class ForwardController : ControllerBase
{
    private const int MaxMessageLength = 4000;
    private static readonly Regex PhonePattern = new(@"^62\d{8,13}$", RegexOptions.Compiled);

    private readonly IGatewayService _gatewayService;
    private readonly RelaySettings _settings;
    private readonly ILogger<ForwardController> _logger;

    public ForwardController(IGatewayService gatewayService, IOptions<RelaySettings> settings, ILogger<ForwardController> logger)
    {
        _gatewayService = gatewayService;
        _settings = settings.Value;
        _logger = logger;
    }

    [HttpPost("api/forward")]
    [EnableRateLimiting("forward")]
    public async Task<IActionResult> ForwardAsync([FromBody] ForwardRequestDTO request, CancellationToken ct)
    {
        if (!TokenValidator.IsValid(Request.Headers.Authorization, _settings.Token))
        {
            _logger.LogWarning("Rejected forward with invalid token from {RemoteIp}", HttpContext.Connection.RemoteIpAddress);
            return StatusCode(StatusCodes.Status401Unauthorized);
        }

        var phone = request.Phone ?? "";
        var message = request.Message ?? "";
        if (!PhonePattern.IsMatch(phone) || message.Length == 0 || message.Length > MaxMessageLength)
            return StatusCode(StatusCodes.Status400BadRequest);

        var status = await _gatewayService.SendAsync(phone, message, ct);
        // Message text is deliberately not logged: it usually carries an OTP.
        _logger.LogInformation("Forwarded to ****{PhoneTail}, gateway answered {Status}", phone[^4..], status);
        return StatusCode(status);
    }
}
