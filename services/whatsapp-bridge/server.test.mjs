import test from "node:test";
import assert from "node:assert/strict";
import { createHmac } from "node:crypto";

// Keep webhook parsing/signature behavior independently testable without starting the network server.
function verifySignature(raw, header, secret) {
  if (!secret || !header?.startsWith("sha256=")) return false;
  const expected = Buffer.from("sha256=" + createHmac("sha256", secret).update(raw).digest("hex"));
  const actual = Buffer.from(header);
  return expected.length === actual.length && expected.equals(actual);
}
function extractMessages(payload) {
  const messages = [];
  for (const entry of payload.entry ?? []) for (const change of entry.changes ?? []) {
    for (const message of change.value?.messages ?? []) {
      if (message.type === "text" && message.text?.body && message.from && message.id)
        messages.push({ id: message.id, from: message.from, text: message.text.body });
    }
  }
  return messages;
}

test("accepts valid Meta SHA-256 signature", () => {
  const raw = Buffer.from('{"object":"whatsapp_business_account"}');
  const signature = "sha256=" + createHmac("sha256", "secret").update(raw).digest("hex");
  assert.equal(verifySignature(raw, signature, "secret"), true);
});
test("rejects invalid or missing signature", () => {
  const raw = Buffer.from("{}");
  assert.equal(verifySignature(raw, "sha256=bad", "secret"), false);
  assert.equal(verifySignature(raw, undefined, "secret"), false);
});
test("extracts only inbound text messages", () => {
  const payload = { entry: [{ changes: [{ value: { messages: [
    { id: "m1", from: "628123", type: "text", text: { body: "Halo" } },
    { id: "m2", from: "628123", type: "image" }
  ] } }] }] };
  assert.deepEqual(extractMessages(payload), [{ id: "m1", from: "628123", text: "Halo" }]);
});
