using System.Net;
using Microsoft.AspNetCore.Http;
using SmsRelay.Services.Utilities;

namespace SmsRelay.Tests;

public class RateLimitKeyTests
{
    private static HttpContext Request(string? authorization, string ip)
    {
        var http = new DefaultHttpContext();
        http.Connection.RemoteIpAddress = IPAddress.Parse(ip);
        if (authorization != null) http.Request.Headers.Authorization = authorization;
        return http;
    }

    [Fact]
    public void ValidToken_GetsItsOwnBucket_NotSharedWithStrangers()
    {
        Assert.Equal("device", RateLimitKey.For(Request("Bearer secret", "10.0.0.1"), "secret"));
        Assert.Equal("device", RateLimitKey.For(Request("Bearer secret", "10.0.0.2"), "secret"));
    }

    [Fact]
    public void InvalidToken_IsBucketedPerIp()
    {
        Assert.Equal("ip:10.0.0.9", RateLimitKey.For(Request("Bearer wrong", "10.0.0.9"), "secret"));
        Assert.Equal("ip:10.0.0.8", RateLimitKey.For(Request(null, "10.0.0.8"), "secret"));
    }
}
