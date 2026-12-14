# Backend setup and environment variables

## Requirements

- Java 21
- PowerShell on Windows
- Maven Wrapper included in this backend
- An approved PostgreSQL development/test database for application startup

Run commands from `dispute-management\backend`. The active Java package is
`com.virtusa.dispute`; there is one `DisputeApplication` entry point in this
backend.

## Database environment

The application reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from the
process environment. Do not place real values in `application.properties`,
commands, source control, screenshots, logs, or chat. The application keeps
`spring.jpa.hibernate.ddl-auto=validate`; it does not create or update tables.
Flyway dependencies are installed but Flyway defaults to disabled
(`FLYWAY_ENABLED=false`).

The repository launcher (`.\start-backend.ps1` from the workspace root) prompts
for all three values using hidden input, keeps them in process scope, and forces
`FLYWAY_ENABLED=false`. It still starts the normal application with the
configured database account; it is not a read-only inspection tool and must
not be used for the Neon preflight.

To enter the values without echoing them into the terminal, run this in the
PowerShell terminal that will start the backend:

```powershell
function Set-ProcessSecret {
    param([string]$Name)
    $secureValue = Read-Host -Prompt "Enter $Name (input hidden)" -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureValue)
    try {
        [Environment]::SetEnvironmentVariable(
            $Name,
            [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer),
            'Process')
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
        $secureValue.Dispose()
    }
}

Set-ProcessSecret 'DB_URL'
Set-ProcessSecret 'DB_USERNAME'
Set-ProcessSecret 'DB_PASSWORD'
```

The values are held in the current PowerShell process environment so the child
Java process can use them. Check presence without displaying values:

```powershell
foreach ($name in @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD')) {
    if ([string]::IsNullOrWhiteSpace(
        [Environment]::GetEnvironmentVariable($name, 'Process'))) {
        Write-Output "$name=UNSET"
    }
    else {
        Write-Output "$name=SET"
    }
}
```

Use only a team-approved development database. Do not point startup or write
requests at Neon/production until the read-only schema/history preflight,
backup/branch verification, and explicit migration approval are complete.
Do not set `FLYWAY_ENABLED=true` as part of routine startup. After stopping the
application, clear the process variables:

```powershell
foreach ($name in @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD')) {
    [Environment]::SetEnvironmentVariable($name, $null, 'Process')
}
```

## Standalone Neon preflight

For schema inspection, use the direct JDBC utility at
[`tools/NeonPreflight.java`](../tools/NeonPreflight.java) through
[`tools/run-neon-preflight.ps1`](../tools/run-neon-preflight.ps1), not the
application launcher. From the workspace root, run:

```powershell
.\backend\tools\run-neon-preflight.ps1
```

The utility reads process-scoped variables only, requires a PostgreSQL JDBC URL
with `sslmode=require` (or stronger verification mode), sets JDBC read-only
mode, checks for detected database write privileges, and executes only
`SELECT` statements. It does not start Spring Boot or invoke Flyway.

Before the privilege gate, it reports the connected database role and
`TEMPORARY` database privilege. If the role is rejected, it reports the
specific matching role attributes, grants, ownership checks, and disallowed
memberships. This adds diagnostic detail without relaxing the privilege gate;
`TEMPORARY` is reported but is not itself a gate.

The runner requires a Java 21 JDK (`java` and `javac`) and the PostgreSQL JDBC
driver in the local Maven cache. It compiles the packaged source into
`backend\target\neon-preflight-classes` and runs that class with the driver on
the runtime classpath.

The account must already be a dedicated Neon login with database-level
read-only privileges; JDBC read-only mode alone is not sufficient. The utility
does not create roles or change grants. Its check can reject detected write
capabilities, but cannot prove from metadata alone that the selected login was
designated as the team's dedicated preflight account in Neon Console. If no
such account exists, stop and provision one in Neon Console before running it.
The inventory reports metadata and application-table counts, not row contents.

## Application-role privilege check

Before starting the application, run
[`tools/check-neon-app-privileges.ps1`](../tools/check-neon-app-privileges.ps1)
from the backend directory. It fixes the database username to `virtusa_app`,
prompts for the JDBC URL and password with hidden input, and checks privileges
in a JDBC/PostgreSQL read-only transaction. It reports only sanitized role,
database, schema, table, identity-sequence, ownership, and privilege results.
The transaction is rolled back; the checker does not inspect row contents,
change grants, run Flyway, or start Spring Boot. If database variables are
already set in the process, it asks before ignoring them and prompting for
fresh values; it restores the prior process environment afterward.

Run it from PowerShell with:

```powershell
.\tools\check-neon-app-privileges.ps1
```

The checker reports missing or excess privileges but never grants or revokes
them. Review the results with the database administrator before any permission
changes. Keep the application role separate from the SELECT-only preflight
account and from the migration/database-owner account.

## Build, test, and run

Run the database-independent automated suite and package:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd package -DskipTests
```

Only after the database preflight, backup/branch verification, and approval of
the exact migration sequence, the application may be started after setting the
environment variables and confirming the target schema:

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on port `8080`. Startup requires a database connection and
Hibernate schema validation. It does not run the draft migrations by default.
Registration, login, and dispute writes require CSRF tokens; the browser client
retrieves them from `GET /api/auth/csrf`. See
[API_DOCUMENTATION.md](API_DOCUMENTATION.md) for role-based access.

## Documentation

- [API contract](API_DOCUMENTATION.md)
- [API testing guide](API_TESTING.md)
- [Database schema and migration guide](DATABASE_SCHEMA.md)
- [Team integration matrix](TEAM_INTEGRATION.md)
- [Security decision record](SECURITY_DECISIONS.md)
