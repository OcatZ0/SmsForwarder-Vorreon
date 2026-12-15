using Microsoft.AspNetCore.RateLimiting;
using Serilog;
using SmsRelay.Models.Settings;
using SmsRelay.Services.Implementations;
using SmsRelay.Services.Interfaces;

var logPath = Path.Combine(
    Environment.GetFolderPath(Environment.SpecialFolder.CommonApplicationData),
    "AppLogs",
    "SmsRelay-Filltech",
    "worker-.log"
);

Log.Logger = new LoggerConfiguration()
    .WriteTo.Console()
    .WriteTo.File(
        path: logPath,
        rollingInterval: RollingInterval.Day,
        retainedFileCountLimit: 7
    )
    .CreateLogger();

var builder = WebApplication.CreateBuilder(args);
builder.Host.UseSerilog();

builder.Services.Configure<RelaySettings>(builder.Configuration.GetSection("Relay"));
builder.Services.Configure<GatewaySettings>(builder.Configuration.GetSection("Gateway"));
builder.Services.AddHttpClient<IGatewayService, GatewayService>(client => client.Timeout = TimeSpan.FromSeconds(20));
builder.Services.AddControllers();
builder.Services.AddRateLimiter(options =>
{
    options.RejectionStatusCode = StatusCodes.Status429TooManyRequests;
    options.AddFixedWindowLimiter("forward", limiter =>
    {
        limiter.PermitLimit = 60;
        limiter.Window = TimeSpan.FromMinutes(1);
    });
});

var app = builder.Build();

app.UseRateLimiter();
app.MapControllers();
app.MapGet("/health", () => Results.Ok("Healthy"));

Log.Information("SmsRelay started");
app.Run();
