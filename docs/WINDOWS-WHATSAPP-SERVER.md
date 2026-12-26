# Aiwidia Windows Server — WhatsApp Business

This folder describes the Windows host deployment target. The Windows host is the always-on WhatsApp webhook + local GGUF inference host. Android is a management/client device, not the public webhook endpoint.

## Components

- Node.js 20 WhatsApp Cloud API bridge: `../whatsapp-bridge`.
- Aiwidia local inference: native llama.cpp bridge linked in the Windows desktop build.
- Rust Agent Core: policy gate before any customer reply.
- A local adapter process must expose `POST /v1/whatsapp/reply` on loopback only and require `AIWIDIA_AGENT_TOKEN`. It must use the local GGUF model and Rust policy. It must not expose model inference directly to the public internet.

## Network topology

Meta -> public HTTPS reverse proxy / managed tunnel -> WhatsApp bridge (port 8080) -> loopback-only Aiwidia adapter (127.0.0.1:8765) -> local GGUF model.

Only the webhook bridge is public. Never expose port 8765. Configure firewall rules accordingly.

## Windows host requirements

- Windows 10/11 x64 (or Windows Server supported by Node 20).
- 16 GB RAM minimum recommended for smaller quantized models; 32 GB+ recommended for larger GGUF models.
- SSD with sufficient free space for model and logs.
- Stable internet and power; configure automatic restart after power failure.
- Node.js 20 LTS or later.
- A model GGUF compatible with the llama.cpp revision pinned by this repository.

## Configure

1. Build and install the Aiwidia Windows desktop/native runtime from the GitHub Actions artifact.
2. Load a compatible GGUF model and confirm local inference works before connecting WhatsApp.
3. Implement/run the local adapter on 127.0.0.1:8765. Require a long random bearer token; call Rust evaluate first. For unsafe/uncertain intents return safeToSend=false. Only greetings or verified manual catalog answers may be auto-sent. The adapter must never invent price, stock, lead time, discounts, or confirm an order.
4. Deploy the bridge container/service from `services/whatsapp-bridge`.
5. Set secrets only in Windows service environment or a secrets manager: WHATSAPP_VERIFY_TOKEN, META_APP_SECRET, WHATSAPP_ACCESS_TOKEN, WHATSAPP_PHONE_NUMBER_ID, AIWIDIA_AGENT_URL=http://127.0.0.1:8765/v1/whatsapp/reply, AIWIDIA_AGENT_TOKEN. Do not put real values in files, GitHub, chat, or APK.
6. Publish bridge port 8080 through a stable HTTPS domain/tunnel. Configure Meta webhook callback as `https://YOUR_DOMAIN/webhook`, verify token as WHATSAPP_VERIFY_TOKEN, and subscribe to `messages`.
7. Start bridge and adapter as Windows services with automatic restart. Monitor logs, uptime, disk, model memory, and webhook delivery.

## Current implementation truth

The WhatsApp bridge, signature validation, outbound Cloud API sender, container packaging, and CI tests exist. The Android/Windows native llama.cpp build exists. However, a Windows local agent adapter joining the WhatsApp bridge to a loaded GGUF model has not yet been implemented or verified. The Windows app's current model loading path is UI-driven and does not expose a headless local service. Therefore this repository is not yet production-ready for automatic customer replies. Do not connect a real customer number until that adapter, persistent message deduplication/queue, monitoring, Meta onboarding, and end-to-end tests are complete.

## Operations and safety

- Start with Meta's test number and a small allowlist of testers.
- Respect Meta's current customer service window, approved template, opt-in, and messaging policy requirements.
- Use a human handoff for negotiation, discounts, complaints, order requests, personal data requests, uncertain facts, and unsupported message types.
- Keep a kill switch to stop automated replies immediately.
