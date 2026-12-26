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
- `AIWIDIA_AGENT_URL`: private HTTPS endpoint for the Aiwidia agent adapter (default localhost:8765).\n- `AIWIDIA_AGENT_TOKEN`: long random bearer secret shared only between the bridge and the private agent adapter.

## Agent adapter contract

POST JSON:
```json
{"channel":"whatsapp","sender":"628...","message":"Apakah tersedia kain?","messageId":"wamid..."}
```

Response:
```json
{"safeToSend":true,"reply":"Silakan informasikan jenis dan kebutuhan kainnya."}
```

The adapter must require `Authorization: Bearer <AIWIDIA_AGENT_TOKEN>` and call Aiwidia's local model and policy core. It must not return `safeToSend: true` for a price that is not in the manually maintained catalog, negotiation/discount requests, complaints, unknown facts, or unconfirmed orders. Those cases should be escalated to the owner (safeToSend false).

## Run locally

Requires Node.js 20+:
```sh
npm test
WHATSAPP_VERIFY_TOKEN='set-a-random-secret' META_APP_SECRET='...' WHATSAPP_ACCESS_TOKEN='...' WHATSAPP_PHONE_NUMBER_ID='...' node server.mjs
```

Expose the service through a public HTTPS endpoint before configuring Meta's webhook callback URL as `https://YOUR_HOST/webhook`; subscribe to the `messages` field. The GET verification token must match `WHATSAPP_VERIFY_TOKEN`.

## Production gaps (must be completed before live auto-replies)

1. The repository includes a llama.cpp/GGUF native inference bridge, but the Android app currently loads and invokes it locally from its UI. A secure agent adapter that exposes the loaded local model to the WhatsApp bridge has not yet been implemented or tested. Do not enable customer auto-replies until this adapter is available and validated.
2. Replace in-memory deduplication with durable storage (SQLite/Postgres/Redis) and a retry queue.
3. Add rate limiting, structured audit logs, health/metrics, secret manager, and deployment monitoring.
4. Use a persistent, always-reachable host. A phone behind mobile NAT is not a reliable public webhook host; use a secure outbound tunnel/agent connection or a controlled server relay to the local model device. The local model must be loaded on the device before it can answer.
5. Verify the current Meta API version and applicable message-window/template/pricing rules before production.

Do not commit credentials, customer message content, or personal data to the repository.
