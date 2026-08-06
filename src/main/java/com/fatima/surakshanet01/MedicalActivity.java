package com.fatima.surakshanet01;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;

public class MedicalActivity extends AppCompatActivity {

    private LinearLayout listGuides;
    private EditText     etSearch;

    private List<MedicalGuide> allGuides;
    private List<MedicalGuide> filtered;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medical);

        listGuides = findViewById(R.id.listGuides);
        etSearch   = findViewById(R.id.etSearch);

        allGuides = MedicalGuide.getAllGuides();
        filtered  = new ArrayList<>(allGuides);

        renderGuides(filtered);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                filterGuides(s.toString().trim().toLowerCase());
            }
        });
    }

    private void filterGuides(String query) {
        filtered.clear();
        if (query.isEmpty()) {
            filtered.addAll(allGuides);
        } else {
            for (MedicalGuide g : allGuides) {
                if (g.title.toLowerCase().contains(query)
                        || g.summary.toLowerCase().contains(query)) {
                    filtered.add(g);
                }
            }
        }
        renderGuides(filtered);
    }

    private void renderGuides(List<MedicalGuide> guides) {
        listGuides.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (MedicalGuide guide : guides) {
            View row = inflater.inflate(
                    R.layout.item_medical_guide, listGuides, false);

            ((TextView) row.findViewById(R.id.tvGuideEmoji)).setText(guide.emoji);
            ((TextView) row.findViewById(R.id.tvGuideTitle)).setText(guide.title);
            ((TextView) row.findViewById(R.id.tvGuideSummary)).setText(guide.summary);

            row.setOnClickListener(v -> showGuideDetail(guide));
            listGuides.addView(row);
        }

        if (guides.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No guides found.");
            tv.setTextColor(getColor(R.color.text_secondary));
            tv.setPadding(0, 32, 0, 0);
            listGuides.addView(tv);
        }
    }

    private void showGuideDetail(MedicalGuide guide) {
        View view = LayoutInflater.from(this)
                .inflate(R.layout.activity_medical_detail, null);

        ((TextView) view.findViewById(R.id.tvDetailEmoji)).setText(guide.emoji);
        ((TextView) view.findViewById(R.id.tvDetailTitle)).setText(guide.title);
        ((TextView) view.findViewById(R.id.tvDetailSummary)).setText(guide.summary);

        LinearLayout layoutSteps    = view.findViewById(R.id.layoutSteps);
        LinearLayout layoutWarnings = view.findViewById(R.id.layoutWarnings);

        for (int i = 0; i < guide.steps.size(); i++) {
            layoutSteps.addView(
                    makeStepView(i + 1, guide.steps.get(i), false));
        }
        for (String warning : guide.warnings) {
            layoutWarnings.addView(makeStepView(0, warning, true));
        }

        new AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton("Close", null)
                .show();
    }

    private View makeStepView(int number, String text, boolean isWarning) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 0, 0, 12);

        TextView num = new TextView(this);
        if (isWarning) {
            num.setText("⚠");
            num.setTextColor(getColor(R.color.accent_red));
        } else {
            num.setText(number + ".");
            num.setTextColor(getColor(R.color.accent_green));
        }
        num.setTextSize(14);
        num.setMinWidth(36);
        row.addView(num);

        TextView content = new TextView(this);
        content.setText(text);
        content.setTextColor(getColor(R.color.text_primary));
        content.setTextSize(14);
        content.setLineSpacing(4, 1);
        row.addView(content);

        return row;
    }
}
