# FunSell

A secure inventory-based item selling plugin for Paper servers.

## Requirements
- Paper 26.4.1
- Java 25
- Vault and an economy provider (FunEconomy)

## Features
- One player command: `/sell`
- Inventory GUI with confirmation and cancellation
- Individual, explicit prices generated from the target Paper Material registry during the Maven build
- Vault economy payouts using decimal-safe calculations
- Strict item metadata checks; non-plain items are rejected by default
- Bedrock-compatible inventory layout through Geyser/Floodgate

## Installation
1. Install Vault and FunEconomy.
2. Copy `FunSell.jar` into `plugins/`.
3. Restart the server.
4. Configure `config.yml`, `messages.yml` and `prices.yml`.

## Command and permissions
- `/sell` — opens the selling inventory.
- `funsell.use` — use the selling inventory (default: true).\n- `funsell.admin` — run `/sell reload` (default: op).\n\n`/sell reload` reloads the config, messages and price list without restarting the server.

## Prices
The build generator reads the Paper API Material registry and writes a complete `prices.yml` into the JAR. Every included item gets its own explicit numeric price. Edit the generated file in the plugin folder; use `/sell reload` to reload it. Items missing from the file are not sellable.

## Build
```bash
mvn -B clean verify
```

The generated JAR is placed in `target/FunSell-1.0.0.jar`.
