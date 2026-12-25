# Shared Core — Phase 2 foundation

## Purpose
The `:core` module contains platform-independent business models and deterministic agent safety rules. Android and Windows depend on this module so critical business behavior is not separately reimplemented in each UI.

## Current shared models
- Customer
- Product with nullable owner-maintained price in whole rupiah
- ConversationMessage and message direction

## Current safety policy
- Greetings may be auto-replied.
- Price questions may be auto-replied only when an exact manual price is available.
- Missing/invalid prices are never guessed.
- Negotiation, discount requests, complaints, and order requests require owner review.
- Unknown questions default to owner review.

## Important limitations
This policy is a deterministic first guard, not the local language model and not a production WhatsApp agent. It does not yet persist data or synchronize devices. The Android Room database remains the Android persistence adapter; a Windows persistence adapter and secure sync service are separate tasks.

## Tests
Run `gradle :core:test`. Android and desktop CI builds compile against the shared module.
