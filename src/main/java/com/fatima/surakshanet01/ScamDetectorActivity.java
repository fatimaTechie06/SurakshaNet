package com.fatima.surakshanet01;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.*;

public class ScamDetectorActivity extends AppCompatActivity {

    private static final int PICK_IMAGE = 201;

    // Views
    private EditText     etInput;
    private Button       btnAnalyse, btnUpload, btnClear, btnVoice;
    private ImageView    imgScreenshot;
    private TextView     tvExtracted, tvResultIcon, tvResultVerdict;
    private TextView     tvResultConfidence, tvResultAdvice;
    private LinearLayout cardResult, layoutReasons, layoutAwareness;
    private ProgressBar  progressBar;
    private Spinner      spinnerLanguage;

    // Services
    private ClaudeApiService   claudeService;
    private TextToSpeech       tts;
    private TextRecognizer     ocrRecognizer;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private String lastVoiceText = "";

    // Language options
    private static final String[] LANGUAGE_NAMES = {
            "English", "Hindi", "Marathi", "Tamil", "Telugu",
            "Bengali", "Kannada", "Gujarati", "Punjabi", "Urdu"
    };
    private static final Locale[] LANGUAGE_LOCALES = {
            Locale.ENGLISH,
            new Locale("hi"),
            new Locale("mr"),
            new Locale("ta"),
            new Locale("te"),
            new Locale("bn"),
            new Locale("kn"),
            new Locale("gu"),
            new Locale("pa"),
            new Locale("ur")
    };

    // Real scam examples for awareness section
    private static final ScamExample[] EXAMPLES = {
            new ScamExample(
                    "OTP Fraud",
                    "Bank Alert",
                    "Dear Customer, Your SBI account has been blocked. "
                            + "Verify immediately by calling 9876543210 and share your OTP to unblock.",
                    new String[]{"Asks for OTP", "Fake bank impersonation",
                            "Creates urgency", "Unknown phone number"}
            ),
            new ScamExample(
                    "KYC Scam",
                    "TRAI Notice",
                    "Your mobile number will be disconnected in 24 hours due to incomplete KYC. "
                            + "Click bit.ly/kyc-verify to update now. Ignore at your risk.",
                    new String[]{"Impersonates TRAI", "Fake deadline pressure",
                            "Suspicious short link", "Threatening language"}
            ),
            new ScamExample(
                    "Lottery Scam",
                    "Prize Winner",
                    "Congratulations! You have won Rs 25,00,000 in KBC Lucky Draw. "
                            + "Send Rs 5000 processing fee via UPI to claim your prize immediately.",
                    new String[]{"Too good to be true", "Advance fee fraud",
                            "No legitimate lottery asks for payment", "Urgency tactic"}
            ),
            new ScamExample(
                    "Job Fraud",
                    "Work From Home",
                    "Earn Rs 50,000/month working from home. No experience needed. "
                            + "Pay Rs 2000 registration fee. WhatsApp +91-XXXXXXXXXX",
                    new String[]{"Upfront payment required", "Unrealistic income promise",
                            "No company name", "WhatsApp-only contact"}
            ),
            new ScamExample(
                    "Delivery Scam",
                    "FedEx/Amazon",
                    "Your package is on hold due to customs duty Rs 199. "
                            + "Pay now at: amaz0n-delivery.in/pay to release shipment.",
                    new String[]{"Fake domain (amaz0n)", "Unexpected payment request",
                            "Impersonates delivery company", "Small amount to seem legitimate"}
            ),
            new ScamExample(
                    "Investment Scam",
                    "Stock Tips",
                    "Join our Telegram group for guaranteed 300% returns on stocks. "
                            + "Limited seats. SEBI registered advisor. DM for free trial.",
                    new String[]{"Guaranteed returns (illegal claim)", "Telegram-only group",
                            "Urgency: limited seats", "Unverifiable SEBI claim"}
            )
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scam_detector);

        bindViews();
        setupLanguageSpinner();
        setupTTS();
        setupOCR();
        claudeService = new ClaudeApiService();

        loadAwarenessExamples();

        btnAnalyse.setOnClickListener(v -> runAnalysis());
        btnUpload.setOnClickListener(v -> pickImage());
        btnClear.setOnClickListener(v -> clearScreenshot());
        btnVoice.setOnClickListener(v -> speakResult());
    }

    // ── View binding ──────────────────────────────────────────────────────

    private void bindViews() {
        etInput           = findViewById(R.id.etScamInput);
        btnAnalyse        = findViewById(R.id.btnAnalyse);
        btnUpload         = findViewById(R.id.btnUploadScreenshot);
        btnClear          = findViewById(R.id.btnClearScreenshot);
        btnVoice          = findViewById(R.id.btnVoiceAlert);
        imgScreenshot     = findViewById(R.id.imgScreenshot);
        tvExtracted       = findViewById(R.id.tvExtractedText);
        tvResultIcon      = findViewById(R.id.tvResultIcon);
        tvResultVerdict   = findViewById(R.id.tvResultVerdict);
        tvResultConfidence= findViewById(R.id.tvResultConfidence);
        tvResultAdvice    = findViewById(R.id.tvResultAdvice);
        cardResult        = findViewById(R.id.cardResult);
        layoutReasons     = findViewById(R.id.layoutReasons);
        layoutAwareness   = findViewById(R.id.layoutAwareness);
        progressBar       = findViewById(R.id.progressBar);
        spinnerLanguage   = findViewById(R.id.spinnerLanguage);
    }

    // ── Language spinner ──────────────────────────────────────────────────

    private void setupLanguageSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, LANGUAGE_NAMES);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapter);
    }

    private String getSelectedLanguageName() {
        return LANGUAGE_NAMES[spinnerLanguage.getSelectedItemPosition()];
    }

    private Locale getSelectedLocale() {
        return LANGUAGE_LOCALES[spinnerLanguage.getSelectedItemPosition()];
    }

    // ── TTS setup ─────────────────────────────────────────────────────────

    private void setupTTS() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.getDefault());
            }
        });
    }

    private void speakResult() {
        if (lastVoiceText.isEmpty()) return;

        // Switch TTS to selected regional language
        int result = tts.setLanguage(getSelectedLocale());
        if (result == TextToSpeech.LANG_NOT_SUPPORTED
                || result == TextToSpeech.LANG_MISSING_DATA) {
            tts.setLanguage(Locale.ENGLISH);
        }

        tts.speak(lastVoiceText, TextToSpeech.QUEUE_FLUSH, null, "scam_result");
    }

    // ── OCR setup ─────────────────────────────────────────────────────────

    private void setupOCR() {
        ocrRecognizer = TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS);
    }

    // ── Image picking ─────────────────────────────────────────────────────

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE
                && resultCode == Activity.RESULT_OK
                && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null) processScreenshot(imageUri);
        }
    }

    private void processScreenshot(Uri uri) {
        Glide.with(this).load(uri).into(imgScreenshot);
        imgScreenshot.setVisibility(View.VISIBLE);
        btnClear.setVisibility(View.VISIBLE);

        tvExtracted.setText("Extracting text from image...");
        tvExtracted.setVisibility(View.VISIBLE);

        try {
            Bitmap bitmap = MediaStore.Images.Media
                    .getBitmap(getContentResolver(), uri);
            InputImage image = InputImage.fromBitmap(bitmap, 0);

            ocrRecognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        String extracted = visionText.getText().trim();
                        if (extracted.isEmpty()) {
                            tvExtracted.setText("No text found in image.");
                        } else {
                            tvExtracted.setText("Extracted: " + extracted);
                            // Pre-fill the text box with extracted text
                            if (etInput.getText().toString().trim().isEmpty()) {
                                etInput.setText(extracted);
                            }
                        }
                    })
                    .addOnFailureListener(e ->
                            tvExtracted.setText("OCR failed: " + e.getMessage()));
        } catch (Exception e) {
            tvExtracted.setText("Could not read image: " + e.getMessage());
        }
    }

    private void clearScreenshot() {
        imgScreenshot.setVisibility(View.GONE);
        tvExtracted.setVisibility(View.GONE);
        btnClear.setVisibility(View.GONE);
        imgScreenshot.setImageDrawable(null);
    }

    // ── Analysis ──────────────────────────────────────────────────────────

    private void runAnalysis() {
        String text = etInput.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this,
                    "Please enter a message or upload a screenshot",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Hide previous result, show loading
        cardResult.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);
        btnAnalyse.setEnabled(false);
        btnAnalyse.setText("Analysing...");

        String lang = getSelectedLanguageName();

        claudeService.analyseText(text, lang,
                new ClaudeApiService.ScamCallback() {
                    @Override
                    public void onResult(ClaudeApiService.ScamResult result) {
                        mainHandler.post(() -> showResult(result));
                    }

                    @Override
                    public void onError(String error) {
                        mainHandler.post(() -> {
                            progressBar.setVisibility(View.GONE);
                            btnAnalyse.setEnabled(true);
                            btnAnalyse.setText("Analyse Now");
                            Toast.makeText(ScamDetectorActivity.this,
                                    "Error: " + error, Toast.LENGTH_LONG).show();
                        });
                    }
                });
    }

    private void showResult(ClaudeApiService.ScamResult result) {
        progressBar.setVisibility(View.GONE);
        btnAnalyse.setEnabled(true);
        btnAnalyse.setText("Analyse Now");
        cardResult.setVisibility(View.VISIBLE);

        // Verdict icon + colour
        switch (result.verdict) {
            case "SCAM":
                tvResultIcon.setText("🚨");
                tvResultVerdict.setText("SCAM");
                tvResultVerdict.setTextColor(getColor(R.color.accent_red));
                cardResult.setBackgroundResource(R.drawable.bg_card);
                lastVoiceText = "Warning! This is a scam. " + result.summary
                        + " " + result.advice;
                break;
            case "SUSPICIOUS":
                tvResultIcon.setText("⚠️");
                tvResultVerdict.setText("SUSPICIOUS");
                tvResultVerdict.setTextColor(getColor(R.color.accent_orange));
                lastVoiceText = "Be careful. This message is suspicious. "
                        + result.summary + " " + result.advice;
                break;
            default:
                tvResultIcon.setText("✅");
                tvResultVerdict.setText("SAFE");
                tvResultVerdict.setTextColor(getColor(R.color.accent_green));
                lastVoiceText = "This message appears safe. " + result.summary;
                break;
        }

        tvResultConfidence.setText("Confidence: " + result.confidence + "%");
        tvResultAdvice.setText(result.advice);

        // Reasons
        layoutReasons.removeAllViews();
        for (String reason : result.reasons) {
            addReasonTag(reason, result.verdict);
        }

        // Auto voice for elderly (SCAM verdict)
        if ("SCAM".equals(result.verdict)) {
            mainHandler.postDelayed(this::speakResult, 600);
        }
    }

    private void addReasonTag(String reason, String verdict) {
        View tag = LayoutInflater.from(this)
                .inflate(R.layout.item_reason_tag, layoutReasons, false);
        TextView tv = tag.findViewById(R.id.tvReasonTag);
        tv.setText(reason);

        String bullet;
        int colour;
        switch (verdict) {
            case "SCAM":
                bullet = "🔴  ";
                colour = getColor(R.color.accent_red);
                break;
            case "SUSPICIOUS":
                bullet = "🟡  ";
                colour = getColor(R.color.accent_orange);
                break;
            default:
                bullet = "🟢  ";
                colour = getColor(R.color.accent_green);
        }
        tv.setText(bullet + reason);
        tv.setTextColor(colour);
        layoutReasons.addView(tag);
    }

    // ── Awareness section ─────────────────────────────────────────────────

    private void loadAwarenessExamples() {
        layoutAwareness.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (ScamExample ex : EXAMPLES) {
            View view = inflater.inflate(
                    R.layout.item_scam_example, layoutAwareness, false);

            ((TextView) view.findViewById(R.id.tvExampleType))
                    .setText(ex.type);
            ((TextView) view.findViewById(R.id.tvExampleTitle))
                    .setText(ex.title);
            ((TextView) view.findViewById(R.id.tvExampleMessage))
                    .setText(ex.message);

            LinearLayout flagsLayout =
                    view.findViewById(R.id.layoutExampleFlags);
            for (String flag : ex.redFlags) {
                TextView flagTv = new TextView(this);
                flagTv.setText("⚠ " + flag);
                flagTv.setTextColor(getColor(R.color.accent_orange));
                flagTv.setTextSize(11);
                flagTv.setPadding(0, 2, 0, 2);
                flagsLayout.addView(flagTv);
            }

            // Tap example → pre-fill input for quick test
            view.setOnClickListener(v -> {
                etInput.setText(ex.message);
                Toast.makeText(this,
                        "Message loaded — tap Analyse Now",
                        Toast.LENGTH_SHORT).show();
            });

            layoutAwareness.addView(view);
        }
    }

    // ── ScamExample data class ────────────────────────────────────────────

    private static class ScamExample {
        final String   type, title, message;
        final String[] redFlags;

        ScamExample(String type, String title,
                    String message, String[] redFlags) {
            this.type     = type;
            this.title    = title;
            this.message  = message;
            this.redFlags = redFlags;
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (ocrRecognizer != null) ocrRecognizer.close();
    }
}
