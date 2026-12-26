import http from "node:http";
import { createHmac, timingSafeEqual } from "node:crypto";

const PORT = Number(process.env.PORT || 8080);
const VERIFY_TOKEN = process.env.WHATSAPP_VERIFY_TOKEN || "";
const APP_SECRET = process.env.META_APP_SECRET || "";
const ACCESS_TOKEN = process.env.WHATSAPP_ACCESS_TOKEN || "";
const PHONE_NUMBER_ID = process.env.WHATSAPP_PHONE_NUMBER_ID || "";
const GRAPH_VERSION = process.env.WHATSAPP_GRAPH_VERSION || "v23.0";
const AGENT_URL = process.env.AIWIDIA_AGENT_URL || "http://127.0.0.1:8765/v1/whatsapp/reply";
const AGENT_TOKEN = process.env.AIWIDIA_AGENT_TOKEN || "";
if (!AGENT_TOKEN || AGENT_TOKEN.length < 32) {
  throw new Error("AIWIDIA_AGENT_TOKEN must be set to a random secret of at least 32 characters");
}
const agentHost = new URL(AGENT_URL).hostname;
if (new URL(AGENT_URL).protocol !== "https:" && !["127.0.0.1", "localhost", "::1"].includes(agentHost)) {
  throw new Error("AIWIDIA_AGENT_URL must use HTTPS unless it targets localhost");
}
const seen = new Map();
const MAX_BODY = 1024 * 1024;

function json(res, status, body) {
  res.writeHead(status, { "content-type": "application/json; charset=utf-8" });
  res.end(JSON.stringify(body));
}

function verifySignature(raw, header) {
  if (!APP_SECRET || !header?.startsWith("sha256=")) return false;
  const expected = Buffer.from("sha256=" + createHmac("sha256", APP_SECRET).update(raw).digest("hex"));
  const actual = Buffer.from(header);
  return expected.length === actual.length && timingSafeEqual(expected, actual);
}

async function readBody(req) {
  const chunks = [];
  let size = 0;
  for await (const chunk of req) {
    size += chunk.length;
    if (size > MAX_BODY) throw new Error("Payload too large");
    chunks.push(chunk);
  }
  return Buffer.concat(chunks);
}

function extractMessages(payload) {
  const messages = [];
  for (const entry of payload.entry ?? []) {
    for (const change of entry.changes ?? []) {
      const value = change.value ?? {};
      for (const message of value.messages ?? []) {
        if (message.type === "text" && message.text?.body && message.from && message.id) {
          messages.push({ id: message.id, from: message.from, text: message.text.body });
        }
      }
    }
  }
  return messages;
}

async function sendText(to, body) {
  if (!ACCESS_TOKEN || !PHONE_NUMBER_ID) throw new Error("WhatsApp Cloud API credentials are not configured");
  const response = await fetch(`https://graph.facebook.com/${GRAPH_VERSION}/${PHONE_NUMBER_ID}/messages`, {
    method: "POST",
    headers: { authorization: `Bearer ${ACCESS_TOKEN}`, "content-type": "application/json" },
    body: JSON.stringify({
      messaging_product: "whatsapp",
      recipient_type: "individual",
      to,
      type: "text",
      text: { preview_url: false, body: String(body).slice(0, 4096) }
    })
  });
  if (!response.ok) throw new Error(`WhatsApp send failed: HTTP ${response.status}`);
}

async function handleIncoming(message) {
  if (seen.has(message.id)) return;
  seen.set(message.id, Date.now());
  // The bridge never invents a reply. Aiwidia's local agent must explicitly approve it.
  const response = await fetch(AGENT_URL, {
    method: "POST",
    headers: { "content-type": "application/json", "x-aiwidia-channel": "whatsapp", authorization: `Bearer ${AGENT_TOKEN}` },
    body: JSON.stringify({ channel: "whatsapp", sender: message.from, message: message.text, messageId: message.id })
  });
  if (!response.ok) throw new Error(`Aiwidia agent unavailable: HTTP ${response.status}`);
  const result = await response.json();
  if (result.safeToSend !== true || typeof result.reply !== "string" || !result.reply.trim()) return;
  await sendText(message.from, result.reply.trim());
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://${req.headers.host || "localhost"}`);
  if (req.method === "GET" && url.pathname === "/health") return json(res, 200, { ok: true, service: "aiwidia-whatsapp-bridge" });

  if (req.method === "GET" && url.pathname === "/webhook") {
    const mode = url.searchParams.get("hub.mode");
    const token = url.searchParams.get("hub.verify_token");
    const challenge = url.searchParams.get("hub.challenge");
    if (mode === "subscribe" && VERIFY_TOKEN && token === VERIFY_TOKEN && challenge) {
      res.writeHead(200, { "content-type": "text/plain" });
      return res.end(challenge);
    }
    return json(res, 403, { error: "Webhook verification failed" });
  }

  if (req.method === "POST" && url.pathname === "/webhook") {
    let raw;
    try { raw = await readBody(req); } catch { return json(res, 413, { error: "Payload too large" }); }
    if (!verifySignature(raw, req.headers["x-hub-signature-256"])) return json(res, 401, { error: "Invalid webhook signature" });
    let payload;
    try { payload = JSON.parse(raw.toString("utf8")); } catch { return json(res, 400, { error: "Invalid JSON" }); }
    if (payload.object !== "whatsapp_business_account") return json(res, 404, { error: "Unsupported webhook object" });
    const messages = extractMessages(payload);
    json(res, 200, { received: true });
    for (const message of messages) {
      handleIncoming(message).catch(error => console.error("WhatsApp message processing failed:", error.message));
    }
    const cutoff = Date.now() - 24 * 60 * 60 * 1000;
    for (const [id, timestamp] of seen) if (timestamp < cutoff) seen.delete(id);
    return;
  }

  return json(res, 404, { error: "Not found" });
});

server.listen(PORT, "0.0.0.0", () => console.log(`Aiwidia WhatsApp bridge listening on ${PORT}`));
