using SmsRelay.Services.Utilities;

namespace SmsRelay.Tests;

public class TokenValidatorTests
{
    [Theory]
    [InlineData("Bearer abc", "abc", true)]
    [InlineData("Bearer abc", "", false)]
    [InlineData("Bearer abc", "  ", false)]
    [InlineData(null, "abc", false)]
    [InlineData("abc", "abc", false)]
    [InlineData("Bearer abd", "abc", false)]
    [InlineData("Bearer abcd", "abc", false)]
    public void IsValid_ChecksBearerToken(string? header, string? expected, bool isValid)
    {
        Assert.Equal(isValid, TokenValidator.IsValid(header, expected));
    }
}
