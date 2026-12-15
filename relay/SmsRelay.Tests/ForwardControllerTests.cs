using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.Infrastructure;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using SmsRelay.Controllers;
using SmsRelay.Models.DTOs;
using SmsRelay.Models.Settings;
using SmsRelay.Services.Interfaces;

namespace SmsRelay.Tests;

public class ForwardControllerTests
{
    private class FakeGatewayService : IGatewayService
    {
        public List<(string Phone, string Message)> Calls { get; } = new();

        public Task<int> SendAsync(string phone, string message, CancellationToken ct)
        {
            Calls.Add((phone, message));
            return Task.FromResult(202);
        }
    }

    private static (ForwardController Controller, FakeGatewayService Gateway) Create(string? authorization)
    {
        var gateway = new FakeGatewayService();
        var controller = new ForwardController(gateway, Options.Create(new RelaySettings { Token = "secret" }), NullLogger<ForwardController>.Instance);
        var http = new DefaultHttpContext();
        if (authorization != null) http.Request.Headers.Authorization = authorization;
        controller.ControllerContext = new ControllerContext { HttpContext = http };
        return (controller, gateway);
    }

    private static int? StatusOf(IActionResult result) => (result as IStatusCodeActionResult)?.StatusCode;

    [Fact]
    public async Task WrongToken_Returns401_AndDoesNotCallGateway()
    {
        var (controller, gateway) = Create("Bearer nope");
        var result = await controller.ForwardAsync(new ForwardRequestDTO { Phone = "6281234567890", Message = "OTP 1" }, CancellationToken.None);
        Assert.Equal(401, StatusOf(result));
        Assert.Empty(gateway.Calls);
    }

    [Theory]
    [InlineData("0812345678", "OTP 1")]
    [InlineData("6281234567890", "")]
    [InlineData("62812", "OTP 1")]
    public async Task InvalidInput_Returns400(string phone, string message)
    {
        var (controller, gateway) = Create("Bearer secret");
        var result = await controller.ForwardAsync(new ForwardRequestDTO { Phone = phone, Message = message }, CancellationToken.None);
        Assert.Equal(400, StatusOf(result));
        Assert.Empty(gateway.Calls);
    }

    [Fact]
    public async Task TooLongMessage_Returns400()
    {
        var (controller, _) = Create("Bearer secret");
        var result = await controller.ForwardAsync(new ForwardRequestDTO { Phone = "6281234567890", Message = new string('a', 4001) }, CancellationToken.None);
        Assert.Equal(400, StatusOf(result));
    }

    [Fact]
    public async Task Valid_PassesGatewayStatusThrough()
    {
        var (controller, gateway) = Create("Bearer secret");
        var result = await controller.ForwardAsync(new ForwardRequestDTO { Phone = "6281234567890", Message = "SMS dari BCA (00:12):\nOTP 1" }, CancellationToken.None);
        Assert.Equal(202, StatusOf(result));
        Assert.Equal(("6281234567890", "SMS dari BCA (00:12):\nOTP 1"), Assert.Single(gateway.Calls));
    }
}
