# RUST + C++ native architecture

## Responsibility boundaries
- Rust (rust/agent-core): deterministic business safety policy, message intent routing, owner escalation, and orchestration.
- C++ (native/llama_bridge): native inference backend boundary. This will host llama.cpp and GGUF model execution.
- Kotlin/Compose: Android and Windows user interfaces and platform-specific lifecycle / permissions.
- SQLite: local persistence adapters; synchronization is a separate authenticated service.

## Native boundary
The C++ backend exposes a small C ABI in native/llama_bridge/include/rondapps_llm.h. Rust and platform adapters must call that stable interface rather than depend on C++ classes or compiler-specific mangling.

## Current implementation status
- Rust safety policy is implemented and has unit tests.
- C++ C-ABI bridge builds, but deliberately returns -100 (backend unavailable).
- llama.cpp is not yet linked; no model inference is claimed.
- Android JNI and Windows native-library loading are not yet wired.
- The existing Kotlin :core remains temporarily as a compatibility layer while the Rust implementation is validated on CI. Do not remove it until platform adapters call Rust and parity tests pass.

## Verification
- Rust: cargo test --workspace --manifest-path Cargo.toml
- C++: cmake -S native/llama_bridge -B build/native && cmake --build build/native --config Release
