const { onCall, onRequest, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");

admin.initializeApp();

const anthropicApiKey = defineSecret("ANTHROPIC_API_KEY");
const ownerPhoneNumber = defineSecret("OWNER_PHONE_NUMBER");
const elevenLabsApiKey = defineSecret("ELEVENLABS_API_KEY");
const elevenLabsVoiceId = "9lx2GDtpvyyNBM7O9Mmx";

exports.verifyOwnerPhone = onCall(
  { secrets: [ownerPhoneNumber] },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Phone sign-in is required.");
    }

    const expectedPhoneNumber = ownerPhoneNumber.value().trim();
    const verifiedPhoneNumber = request.auth.token.phone_number;
    const signInProvider = request.auth.token.firebase?.sign_in_provider;
    if (
      !/^\+[1-9]\d{7,14}$/.test(expectedPhoneNumber) ||
      verifiedPhoneNumber !== expectedPhoneNumber ||
      signInProvider !== "phone"
    ) {
      throw new HttpsError("permission-denied", "This phone number is not authorized.");
    }

    return { authorized: true };
  }
);

exports.speakWithElevenLabs = onCall(
  { secrets: [ownerPhoneNumber, elevenLabsApiKey], timeoutSeconds: 60 },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Phone sign-in is required.");
    }

    const expectedPhoneNumber = ownerPhoneNumber.value().trim();
    if (
      !/^\+[1-9]\d{7,14}$/.test(expectedPhoneNumber) ||
      request.auth.token.phone_number !== expectedPhoneNumber ||
      request.auth.token.firebase?.sign_in_provider !== "phone"
    ) {
      throw new HttpsError("permission-denied", "This phone number is not authorized.");
    }

    const text = typeof request.data?.text === "string" ? request.data.text.trim() : "";
    if (!text || text.length > 2500) {
      throw new HttpsError("invalid-argument", "Text must be between 1 and 2500 characters.");
    }
    const requestedSpeed = Number(request.data?.speed ?? 1);
    const speed = Number.isFinite(requestedSpeed)
      ? Math.min(Math.max(requestedSpeed, 0.7), 1.2)
      : 1;

    const response = await fetch(
      `https://api.elevenlabs.io/v1/text-to-speech/${elevenLabsVoiceId}?output_format=mp3_44100_128`,
      {
        method: "POST",
        headers: {
          "xi-api-key": elevenLabsApiKey.value(),
          "content-type": "application/json",
          accept: "audio/mpeg"
        },
        body: JSON.stringify({
          text,
          model_id: "eleven_multilingual_v2",
          voice_settings: { speed }
        })
      }
    );

    if (!response.ok) {
      const errorText = (await response.text()).slice(0, 500);
      console.error("ElevenLabs TTS request failed", response.status, errorText);
      throw new HttpsError("unavailable", "The online voice service could not synthesize speech.");
    }

    const audio = Buffer.from(await response.arrayBuffer());
    if (audio.length === 0 || audio.length > 6 * 1024 * 1024) {
      throw new HttpsError("resource-exhausted", "Generated voice audio is outside the allowed size.");
    }
    return { audioContent: audio.toString("base64"), contentType: "audio/mpeg" };
  }
);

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
