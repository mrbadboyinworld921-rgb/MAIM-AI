const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");

admin.initializeApp();

const anthropicApiKey = defineSecret("ANTHROPIC_API_KEY");

function corsHeaders(res) {
  res.set("Access-Control-Allow-Origin", "*");
  res.set("Access-Control-Allow-Headers", "Authorization, Content-Type");
  res.set("Access-Control-Allow-Methods", "POST, OPTIONS");
}

exports.claude = onRequest(
  { secrets: [anthropicApiKey], timeoutSeconds: 540, memory: "256MiB" },
  async (req, res) => {
    corsHeaders(res);
    if (req.method === "OPTIONS") {
      res.status(204).send("");
      return;
    }
    if (req.method !== "POST" || req.path !== "/claude/messages") {
      res.status(404).json({ error: "Not found" });
      return;
    }

    const authorization = req.get("authorization") || "";
    const token = authorization.startsWith("Bearer ")
      ? authorization.slice(7)
      : "";
    if (!token) {
      res.status(401).json({ error: "Firebase authentication required" });
      return;
    }

    try {
      await admin.auth().verifyIdToken(token);
    } catch (error) {
      res.status(401).json({ error: "Invalid Firebase authentication" });
      return;
    }

    const messages = Array.isArray(req.body?.messages) ? req.body.messages : [];
    if (messages.length === 0) {
      res.status(400).json({ error: "Messages are required" });
      return;
    }
    if (messages.length > 40) {
      res.status(400).json({ error: "Message history is too large" });
      return;
    }

    const response = await fetch("https://api.anthropic.com/v1/messages", {
      method: "POST",
      headers: {
        "x-api-key": anthropicApiKey.value(),
        "anthropic-version": "2023-06-01",
        "content-type": "application/json"
      },
      body: JSON.stringify({
        model: "claude-sonnet-5-5",
        max_tokens: Math.min(
          Math.max(Math.floor(Number(req.body.max_tokens) || 4096), 1),
          128000
        ),
        system: String(req.body.system || "").slice(0, 4000),
        messages: messages
          .slice(-40)
          .map((message) => ({
            role: message.role === "assistant" ? "assistant" : "user",
            content: String(message.content || "").slice(0, 12000)
          }))
      })
    });

    const body = await response.text();
    res.status(response.status);
    res.set("Content-Type", "application/json");
    res.send(body);
  }
);
