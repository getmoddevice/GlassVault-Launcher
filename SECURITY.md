# Security Policy

## Supported Versions

| Version | Supported |
|---|---|
| `main` (unreleased beta) | Yes |
| Older snapshots | No |

## Reporting a Vulnerability

Do not open a public GitHub issue for security vulnerabilities.

Report vulnerabilities privately through GitHub Security Advisories:
https://github.com/getmoddevice/GlassVault-Launcher/security/advisories/new

Include:
- Affected component or file path
- Steps to reproduce or proof of concept
- Android version and device model (if device-specific)
- Potential impact (for example: vault lock bypass, plaintext leak, exported component access, or intent injection)

## Response Timeline

- Initial acknowledgment: within 72 hours
- Triage and severity assessment: within 7 days
- Fix and coordinated disclosure: agreed with the reporter before public advisory publication

## Scope

GlassVault Launcher is an offline application with no network permissions or remote servers. Security reports should focus on local cryptography, key management, vault auto-lock behavior, IPC/ContentProvider boundaries, and Android intent/permission handling.
