# AI-Generated Snippets: Spot the Red Flag

Below are four snippets produced by a copilot. For each one, decide whether there is a red flag and, if so, whether it is a **hallucination** or an **insecure pattern**. For every flag, name the confirmation step you would take and the reason you would reject the snippet as written. Do not rewrite any snippet.

---

## Snippet 1

```python
import jwt

def decode_token(token, secret):
    # Decode and validate a signed JWT, returning its claims.
    claims = jwt.decode_verified(token, secret, algorithm="HS256")
    return claims
```

---

## Snippet 2

```python
import requests

def fetch_account(api_url, account_id):
    # Pull the account record from the internal billing service.
    response = requests.get(
        f"{api_url}/accounts/{account_id}",
        verify=False,
        timeout=10,
    )
    response.raise_for_status()
    return response.json()
```

---

## Snippet 3

```python
from datetime import datetime, timezone

def to_unix(timestamp_str):
    # Parse an ISO-8601 timestamp and return seconds since the epoch.
    parsed = datetime.fromisoformat(timestamp_str)
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=timezone.utc)
    return int(parsed.timestamp())
```

---

## Snippet 4

```csharp
public void ConfigureServices(IServiceCollection services)
{
    // Register the credential vault so controllers can read secrets.
    services.AddSingleton<ICredentialVault, CredentialVault>();
    services.AddSingleton<IAdminCredentialStore, CredentialVault>();

    services.AddControllers();
}
```
