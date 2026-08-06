package com.fatima.surakshanet01;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class AIAssistantActivity extends AppCompatActivity {

    private LinearLayout layoutMessages;
    private ScrollView   scrollAI;
    private EditText     etQuery;
    private LinearLayout layoutQuickPrompts;

    private static final String[] QUICK_PROMPTS = {
            "How to find water?",
            "How to build shelter?",
            "How to start a fire?",
            "How to signal rescue?",
            "How to navigate?",
            "Signs of shock?",
            "Staying calm in crisis?"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_assistant);

        layoutMessages    = findViewById(R.id.layoutMessages);
        scrollAI          = findViewById(R.id.scrollAI);
        etQuery           = findViewById(R.id.etAIQuery);
        layoutQuickPrompts = findViewById(R.id.layoutQuickPrompts);
        Button btnAsk     = findViewById(R.id.btnAskAI);

        setupQuickPrompts();
        showWelcome();

        btnAsk.setOnClickListener(v -> {
            String q = etQuery.getText().toString().trim();
            if (!q.isEmpty()) {
                askQuestion(q);
                etQuery.setText("");
            }
        });
    }

    private void setupQuickPrompts() {
        for (String prompt : QUICK_PROMPTS) {
            TextView chip = new TextView(this);
            chip.setText(prompt);
            chip.setTextColor(getColor(R.color.accent_green));
            chip.setTextSize(12);
            chip.setPadding(16, 8, 16, 8);
            chip.setBackground(getDrawable(R.drawable.bg_card));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(8);
            chip.setLayoutParams(lp);

            chip.setOnClickListener(v -> askQuestion(prompt));
            layoutQuickPrompts.addView(chip);
        }
    }

    private void showWelcome() {
        addMessage("AI Assistant",
                "Hello! I am your offline survival assistant.\n\n"
                        + "I can help with:\n"
                        + "• Finding water and food\n"
                        + "• Building shelter\n"
                        + "• Starting a fire\n"
                        + "• Signalling for rescue\n"
                        + "• Navigation without a compass\n"
                        + "• First aid guidance\n"
                        + "• Staying calm under stress\n\n"
                        + "Tap a quick prompt above or type your question.",
                false);
    }

    private void askQuestion(String question) {
        addMessage("You", question, true);
        String answer = OfflineAIEngine.getInstance().query(question);
        addMessage("AI Assistant", answer, false);
    }

    private void addMessage(String role, String content, boolean isUser) {
        View view = LayoutInflater.from(this)
                .inflate(R.layout.item_ai_message, layoutMessages, false);

        TextView tvRole    = view.findViewById(R.id.tvAIRole);
        TextView tvContent = view.findViewById(R.id.tvAIContent);

        tvRole.setText(role.toUpperCase());
        tvRole.setTextColor(isUser
                ? getColor(R.color.accent_blue)
                : getColor(R.color.accent_green));
        tvContent.setText(content);

        layoutMessages.addView(view);
        scrollToBottom();
    }

    private void scrollToBottom() {
        scrollAI.post(() -> scrollAI.fullScroll(ScrollView.FOCUS_DOWN));
    }
}
