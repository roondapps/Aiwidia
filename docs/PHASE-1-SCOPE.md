# Phase 1 — Android Foundation

## Included
- Kotlin Android application using Jetpack Compose.
- Dashboard shell and navigation placeholders.
- Runtime device information (Android version, model, ABI).
- Room database foundation for companies/customers, products, and messages.
- GitHub Actions workflow for unit tests and debug APK artifact.

## Business configuration
- Business: custom garment manufacturing (konveksi custom).
- Customer segment: companies and institutions.
- Pricing: owner-maintained manual price list. Unknown prices must remain unknown; the AI must never invent prices.

## Not included yet
- Local language model and llama.cpp JNI/NDK integration.
- WhatsApp Business Platform / Cloud API integration.
- Public webhook and message queue.
- Automated order confirmation, quotation, discounts, or production promises.

## Acceptance criteria
1. Android debug build succeeds on JDK 17 / Gradle 8.9.
2. Unit tests pass.
3. APK is uploaded as a GitHub Actions artifact.
4. Dashboard clearly reports that AI and WhatsApp are not connected yet.
