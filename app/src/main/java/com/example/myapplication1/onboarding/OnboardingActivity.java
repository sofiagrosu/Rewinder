package com.example.myapplication1.onboarding;

import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.myapplication1.R;
import com.example.myapplication1.quiz.settings.QuizSettings;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Locale;

/**
 * First-run guide: shown once, when the app is opened for the first time (MainActivity checks
 * QuizSettings.isOnboardingDone()), and again from Settings ("Show the guide again").
 *
 *   page 1  what Rewinder does
 *   page 2  how the questions come (breaks, walking, "bad moment", Practice)
 *   page 3  the user's rhythm: questions per set, pause between sets, quiet hours
 *   page 4  the permissions Android will ask for right after the guide
 *
 * Everything chosen on page 3 is saved immediately in QuizSettings (the same values the
 * Settings screen shows), so "Skip" simply keeps what was chosen so far (or the defaults).
 * The permissions are asked by MainActivity when the guide closes (see onboardingLauncher there).
 */
public class OnboardingActivity extends AppCompatActivity {

    private int[] pageIds;
    private int page = 0;

    private QuizSettings settings;
    private LinearLayout dots;
    private ScrollView pageScroll;
    private MaterialButton btnBack;
    private MaterialButton btnNext;
    private MaterialButton btnSkip;

    private TextView txtSetSizeValue;
    private TextView txtPauseValue;
    private MaterialSwitch switchQuietHours;
    private MaterialButton btnQuietStart;
    private MaterialButton btnQuietEnd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_onboarding);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.onboardingRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        settings = new QuizSettings(this);
        pageIds = new int[]{R.id.page1, R.id.page2, R.id.page3, R.id.page4};
        dots = findViewById(R.id.dots);
        pageScroll = findViewById(R.id.pageScroll);
        btnBack = findViewById(R.id.btnBack);
        btnNext = findViewById(R.id.btnNext);
        btnSkip = findViewById(R.id.btnSkip);

        btnBack.setOnClickListener(v -> showPage(page - 1));
        btnNext.setOnClickListener(v -> {
            if (page == pageIds.length - 1) finishGuide();
            else showPage(page + 1);
        });
        btnSkip.setOnClickListener(v -> finishGuide());

        // system Back: previous page; on the first page it closes the guide (like Skip)
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (page > 0) showPage(page - 1);
                else finishGuide();
            }
        });

        createDots();
        setUpRhythmPage();

        if (savedInstanceState != null) page = savedInstanceState.getInt("page", 0);
        showPage(page);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("page", page);   // keeps the page after a rotation
    }

    // ---------------------------------------------------------------- pages

    private void showPage(int newPage) {
        page = Math.max(0, Math.min(pageIds.length - 1, newPage));
        for (int i = 0; i < pageIds.length; i++) {
            findViewById(pageIds[i]).setVisibility(i == page ? View.VISIBLE : View.GONE);
        }
        pageScroll.scrollTo(0, 0);

        boolean last = page == pageIds.length - 1;
        btnBack.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
        btnNext.setText(last ? R.string.ob_start : R.string.ob_next);
        btnSkip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);

        int current = getColor(R.color.primary);
        int other = getColor(R.color.track);
        for (int i = 0; i < dots.getChildCount(); i++) {
            dots.getChildAt(i).setBackgroundTintList(ColorStateList.valueOf(i == page ? current : other));
        }
    }

    private void createDots() {
        int size = dp(10);
        for (int i = 0; i < pageIds.length; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMarginEnd(dp(8));
            dot.setLayoutParams(params);
            dot.setBackgroundResource(R.drawable.onboarding_dot);
            dots.addView(dot);
        }
    }

    /** Saves "done" (so the guide is not shown again at start-up) and returns to the app. */
    private void finishGuide() {
        settings.setOnboardingDone(true);
        setResult(RESULT_OK);
        finish();
    }

    // ---------------------------------------------------------------- page 3: the rhythm

    private void setUpRhythmPage() {
        txtSetSizeValue = findViewById(R.id.txtSetSizeValue);
        txtPauseValue = findViewById(R.id.txtPauseValue);
        switchQuietHours = findViewById(R.id.switchQuietHours);
        btnQuietStart = findViewById(R.id.btnQuietStart);
        btnQuietEnd = findViewById(R.id.btnQuietEnd);

        findViewById(R.id.btnSetSizeMinus).setOnClickListener(v -> {
            settings.setQuestionsPerSet(settings.getQuestionsPerSet() - 1);   // clamped inside QuizSettings
            showRhythm();
        });
        findViewById(R.id.btnSetSizePlus).setOnClickListener(v -> {
            settings.setQuestionsPerSet(settings.getQuestionsPerSet() + 1);
            showRhythm();
        });
        findViewById(R.id.btnPauseMinus).setOnClickListener(v -> {
            settings.stepMinutesBetweenSets(-1);
            showRhythm();
        });
        findViewById(R.id.btnPausePlus).setOnClickListener(v -> {
            settings.stepMinutesBetweenSets(+1);
            showRhythm();
        });

        switchQuietHours.setChecked(settings.isQuietHoursEnabled());
        switchQuietHours.setOnCheckedChangeListener((button, checked) -> {
            settings.setQuietHoursEnabled(checked);
            showRhythm();
        });
        btnQuietStart.setOnClickListener(v -> pickTime(true));
        btnQuietEnd.setOnClickListener(v -> pickTime(false));

        showRhythm();
    }

    private void showRhythm() {
        txtSetSizeValue.setText(String.valueOf(settings.getQuestionsPerSet()));
        txtPauseValue.setText(getString(R.string.qs_minutes_format, settings.getMinutesBetweenSets()));

        boolean quietOn = settings.isQuietHoursEnabled();
        btnQuietStart.setEnabled(quietOn);
        btnQuietEnd.setEnabled(quietOn);
        btnQuietStart.setText(getString(R.string.qs_from, formatMinute(settings.getQuietStartMinute())));
        btnQuietEnd.setText(getString(R.string.qs_to, formatMinute(settings.getQuietEndMinute())));
    }

    private void pickTime(boolean start) {
        int minute = start ? settings.getQuietStartMinute() : settings.getQuietEndMinute();
        new TimePickerDialog(this, (picker, hour, min) -> {
            int picked = hour * 60 + min;
            if (start) {
                settings.setQuietHours(picked, settings.getQuietEndMinute());
            } else {
                settings.setQuietHours(settings.getQuietStartMinute(), picked);
            }
            showRhythm();
        }, minute / 60, minute % 60, DateFormat.is24HourFormat(this)).show();
    }

    // ---------------------------------------------------------------- helpers

    private static String formatMinute(int minuteOfDay) {
        return String.format(Locale.US, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
