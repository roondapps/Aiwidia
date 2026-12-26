# Aiwidia WhatsApp Business Bridge (initial integration)

This service is the HTTPS webhook edge for the official Meta WhatsApp Cloud API. It does not contain Meta credentials and does not run an AI model.

## Flow

Meta webhook -> signature validation -> message ID deduplication -> Aiwidia local-agent HTTP adapter -> approved reply -> WhatsApp Cloud API.

The bridge sends a reply only when the agent returns `{"safeToSend":true,"reply":"..."}`. Missing/unavailable agent, unapproved replies, unsupported message types, and empty replies are not sent. The agent must enforce Aiwidia's business rules (manual prices only; escalate discounts, complaints, uncertain information and order commitments).

## Environment

- `PORT` (default 8080)
- `WHATSAPP_VERIFY_TOKEN`: random secret chosen by you and entered in Meta webhook setup.
- `META_APP_SECRET`: Meta app secret, used to validate `X-Hub-Signature-256`.
- `WHATSAPP_ACCESS_TOKEN`: server-side system-user access token; never put this in the APK or Git.
- `WHATSAPP_PHONE_NUMBER_ID`: Cloud API phone number ID (not the visible phone number).
- `WHATSAPP_GRAPH_VERSION` (default v23.0; set a currently supported Graph API version from Meta).
- `AIWIDIA_AGENT_URL`: private HTTPS endpoint for the Aiwidia agent adapter (default localhost:8765).
- `AIWIDIA_AGENT_TOKEN`: long random bearer secret (minimum 32 characters) shared only between the bridge and the private agent adapter.

## Agent adapter contract

POST JSON:
```json
{"channel":"whatsapp","sender":"628...","message":"Apakah tersedia kain?","messageId":"wamid..."}
```

Response:
```json
{"safeToSend":true,"reply":"Silakan informasikan jenis dan kebutuhan kainnya."}
```

The Windows adapter is launched by running the packaged desktop application with `--whatsapp-server`. Set `AIWIDIA_GGUF_PATH` to a local GGUF file and `AIWIDIA_AGENT_TOKEN` to a random secret of at least 32 characters. It binds only to `127.0.0.1:8765`. The bridge sends `Authorization: Bearer <AIWIDIA_AGENT_TOKEN>` and the adapter calls Rust policy before local llama.cpp inference. It must not return `safeToSend: true` for a price that is not in the manually maintained catalog, negotiation/discount requests, complaints, unknown facts, or unconfirmed orders. Those cases should be escalated to the owner (safeToSend false).

## Run locally

Requires Node.js 20+:
```sh
npm test
WHATSAPP_VERIFY_TOKEN='set-a-random-secret' META_APP_SECRET='...' WHATSAPP_ACCESS_TOKEN='...' WHATSAPP_PHONE_NUMBER_ID='...' node server.mjs
```

Expose the service through a public HTTPS endpoint before configuring Meta's webhook callback URL as `https://YOUR_HOST/webhook`; subscribe to the `messages` field. The GET verification token must match `WHATSAPP_VERIFY_TOKEN`.

## Production gaps (must be completed before live auto-replies)

1. The headless Windows adapter source now exists and supports greeting-only auto-replies. It has not yet been verified on the user's Windows computer or through a live Meta webhook. Manual catalog lookup is not connected, so all pricing queries are held.
2. Replace in-memory deduplication with durable storage (SQLite/Postgres/Redis) and a retry queue.
3. Add rate limiting, structured audit logs, health/metrics, secret manager, and deployment monitoring.
4. Use a persistent, always-reachable host. A phone behind mobile NAT is not a reliable public webhook host; use a secure outbound tunnel/agent connection or a controlled server relay to the local model device. The local model must be loaded on the device before it can answer.
5. Verify the current Meta API version and applicable message-window/template/pricing rules before production.

Do not commit credentials, customer message content, or personal data to the repository.
