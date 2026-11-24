# Shared resources

Files used by both the backend and the mobile app. Each Gradle build copies them into its own
resources at build time; there is no shared Gradle module.

| File | Purpose | Source | License |
|------|---------|--------|---------|
| `common-passwords.txt` | List of the 10,000 most common passwords, one per line, used by the password policy (spec FR-011a, research R4) | [SecLists](https://github.com/danielmiessler/SecLists) `Passwords/Common-Credentials/10k-most-common.txt` | MIT |
