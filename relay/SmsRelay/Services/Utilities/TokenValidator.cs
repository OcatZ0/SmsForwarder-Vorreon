using System.Security.Cryptography;
using System.Text;

namespace SmsRelay.Services.Utilities;

public static class TokenValidator
{
    private const string Prefix = "Bearer ";

    public static bool IsValid(string? authorizationHeader, string? expectedToken)
    {
        if (string.IsNullOrWhiteSpace(expectedToken)) return false;
        if (authorizationHeader == null || !authorizationHeader.StartsWith(Prefix, StringComparison.Ordinal)) return false;

        var given = Encoding.UTF8.GetBytes(authorizationHeader[Prefix.Length..]);
        var expected = Encoding.UTF8.GetBytes(expectedToken);
        return CryptographicOperations.FixedTimeEquals(given, expected);
    }
}
