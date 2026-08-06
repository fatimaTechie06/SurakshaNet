package com.fatima.surakshanet01;

import okhttp3.*;
import org.json.*;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class ClaudeApiService {

    // Free Gemini API key from https://aistudio.google.com
    private static final String API_KEY = "YOUR_API_KEY_HERE";
    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/"
                    + "gemini-2.5-flash:generateContent?key=" + API_KEY;

    private final OkHttpClient client;

    public interface ScamCallback {
        void onResult(ScamResult result);
        void onError(String error);
    }

    public ClaudeApiService() {
        client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60,    TimeUnit.SECONDS)
                .build();
    }

    public void analyseText(String userText,
                            String languageName,
                            ScamCallback callback) {

        String prompt =
                "You are a scam and fake news detection expert.\n"
                        + "Analyse the following message for scam signals.\n"
                        + "The message may be in any language including " + languageName + ".\n\n"
                        + "Respond ONLY in this exact JSON format (no markdown, no extra text):\n"
                        + "{\n"
                        + "  \"verdict\": \"SAFE\" or \"SUSPICIOUS\" or \"SCAM\",\n"
                        + "  \"confidence\": 0-100,\n"
                        + "  \"reasons\": [\"reason1\", \"reason2\"],\n"
                        + "  \"advice\": \"What the user should do\",\n"
                        + "  \"summary\": \"One sentence plain language summary\"\n"
                        + "}\n\n"
                        + "Scam signals to detect:\n"
                        + "- Asks for OTP, password, bank details, Aadhaar, PAN\n"
                        + "- Fake urgency (act now, limited time, account will be blocked)\n"
                        + "- Too-good-to-be-true offers (lottery, prizes, free money)\n"
                        + "- Impersonates government, bank, TRAI, RBI, police\n"
                        + "- Suspicious links (not official domains, URL shorteners)\n"
                        + "- Requests UPI payment or gift cards\n"
                        + "- Emotional manipulation (fear, greed, curiosity)\n"
                        + "- Requests to keep transaction secret\n\n"
                        + "Message to analyse:\n" + userText;

        JSONObject body = new JSONObject();
        try {
            JSONObject textPart = new JSONObject();
            textPart.put("text", prompt);

            JSONArray parts = new JSONArray();
            parts.put(textPart);

            JSONObject content = new JSONObject();
            content.put("parts", parts);

            JSONArray contents = new JSONArray();
            contents.put(content);

            body.put("contents", contents);

            // Ask Gemini to return JSON only
            JSONObject genConfig = new JSONObject();
            genConfig.put("responseMimeType", "application/json");
            body.put("generationConfig", genConfig);

        } catch (JSONException e) {
            callback.onError("Request build failed: " + e.getMessage());
            return;
        }

        Request request = new Request.Builder()
                .url(API_URL)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        body.toString(),
                        MediaType.parse("application/json")))
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError("Network error: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response)
                    throws IOException {
                String raw = response.body() != null
                        ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    callback.onError("API error " + response.code()
                            + ": " + raw);
                    return;
                }

                try {
                    JSONObject resp = new JSONObject(raw);

                    // Gemini response structure:
                    // candidates[0].content.parts[0].text
                    String text = resp
                            .getJSONArray("candidates")
                            .getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                            .getJSONObject(0)
                            .getString("text")
                            .trim();

                    // Strip accidental markdown fences if any
                    if (text.startsWith("```")) {
                        text = text.replaceAll("```[a-z]*", "").trim();
                    }

                    JSONObject result = new JSONObject(text);
                    ScamResult sr     = new ScamResult();

                    sr.verdict    = result.optString("verdict", "SUSPICIOUS");
                    sr.confidence = result.optInt("confidence", 50);
                    sr.advice     = result.optString("advice", "");
                    sr.summary    = result.optString("summary", "");

                    JSONArray reasons = result.optJSONArray("reasons");
                    if (reasons != null) {
                        sr.reasons = new String[reasons.length()];
                        for (int i = 0; i < reasons.length(); i++) {
                            sr.reasons[i] = reasons.getString(i);
                        }
                    } else {
                        sr.reasons = new String[0];
                    }

                    callback.onResult(sr);

                } catch (JSONException e) {
                    callback.onError("Parse error: " + e.getMessage()
                            + "\nRaw response: " + raw);
                }
            }
        });
    }

    // ── Result model ──────────────────────────────────────────────────────

    public static class ScamResult {
        public String   verdict;
        public int      confidence;
        public String[] reasons;
        public String   advice;
        public String   summary;
    }
}