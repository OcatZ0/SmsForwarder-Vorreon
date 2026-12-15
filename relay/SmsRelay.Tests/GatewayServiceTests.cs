using System.Net;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using SmsRelay.Models.Settings;
using SmsRelay.Services.Implementations;

namespace SmsRelay.Tests;

public class GatewayServiceTests
{
    private class FakeHandler : HttpMessageHandler
    {
        private readonly Func<HttpRequestMessage, HttpResponseMessage> _respond;
        public HttpRequestMessage? Last { get; private set; }

        public FakeHandler(Func<HttpRequestMessage, HttpResponseMessage> respond) => _respond = respond;

        protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken ct)
        {
            Last = request;
            return Task.FromResult(_respond(request));
        }
    }

    private static GatewayService Create(HttpMessageHandler handler) =>
        new(new HttpClient(handler), Options.Create(new GatewaySettings { BaseUrl = "http://127.0.0.1:6969/", SessionId = "sms-forwarder", ApiKey = "key" }), NullLogger<GatewayService>.Instance);

    [Fact]
    public async Task PassesGatewayStatusThrough_WithKeyAndUrl()
    {
        var handler = new FakeHandler(_ => new HttpResponseMessage(HttpStatusCode.Accepted));
        var status = await Create(handler).SendAsync("6281234567890", "OTP 1", CancellationToken.None);
        Assert.Equal(202, status);
        Assert.Equal("http://127.0.0.1:6969/api/sessions/sms-forwarder/send", handler.Last!.RequestUri!.ToString());
        Assert.Equal("key", handler.Last.Headers.GetValues("x-api-key").Single());
    }

    [Fact]
    public async Task GatewayDown_Returns503()
    {
        var handler = new FakeHandler(_ => throw new HttpRequestException("refused"));
        Assert.Equal(503, await Create(handler).SendAsync("6281234567890", "OTP 1", CancellationToken.None));
    }

    [Fact]
    public async Task GatewayTimeout_Returns504_SoThePhoneDoesNotResend()
    {
        var handler = new FakeHandler(_ => throw new TaskCanceledException("timeout"));
        Assert.Equal(504, await Create(handler).SendAsync("6281234567890", "OTP 1", CancellationToken.None));
    }
}
