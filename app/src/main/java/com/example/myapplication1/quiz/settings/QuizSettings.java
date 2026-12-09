package com.example.myapplication1.quiz.settings;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.myapplication1.quiz.trigger.TriggerConfig;

import java.util.HashSet;
import java.util.Set;

/**
 * The user's quiz settings, saved on the phone (SharedPreferences, survives restarts).
 * Read by the quiz (BreakDetector, QuietHoursSource, CalendarBusySource), written by the
 * Settings screen and by the first-run guide (OnboardingActivity).
 *
 * Times of day are stored as "minutes after midnight": 22:00 → 22 * 60 = 1320.
 * Defaults: see TriggerConfig.
 */
public class QuizSettings {

    private static final String FILE = "quiz_settings";

    private static final String QUIET_ENABLED = "quiet_hours_enabled";
    private static final String QUIET_START = "quiet_hours_start_minute";
    private static final String QUIET_END = "quiet_hours_end_minute";
    private static final String CALENDAR_ENABLED = "calendar_enabled";
    private static final String CALENDAR_IDS = "calendar_ids";
    private static final String DAILY_GOAL = "daily_goal";
    private static final String MONITORING = "monitoring_enabled";
    private static final String QUESTIONS_PER_SET = "questions_per_set";
    private static final String MINUTES_BETWEEN_SETS = "minutes_between_sets";
    private static final String ONBOARDING_DONE = "onboarding_done";

    private static final String VERSION = "settings_version";
    private static final int CURRENT_VERSION = 2;   // 2: default quiet hours 22:00 – 07:00 (was 22:00 – 08:00)

    private final SharedPreferences prefs;

    public QuizSettings(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
        migrate();
    }

    /**
     * Runs once on phones that still have settings from an older version of the app.
     * Version 2: quiet hours saved with the OLD default (22:00 – 08:00) are removed, so the new
     * default from TriggerConfig (22:00 – 07:00) applies. Hours the user chose differently stay.
     */
    private void migrate() {
        int version = prefs.getInt(VERSION, 1);
        if (version >= CURRENT_VERSION) return;
        SharedPreferences.Editor editor = prefs.edit();
        if (prefs.getInt(QUIET_START, -1) == 22 * 60 && prefs.getInt(QUIET_END, -1) == 8 * 60) {
            editor.remove(QUIET_START).remove(QUIET_END);
        }
        editor.putInt(VERSION, CURRENT_VERSION).apply();
    }

    // ---------------------------------------------------------------- quiet hours

    public boolean isQuietHoursEnabled() {
        return prefs.getBoolean(QUIET_ENABLED, TriggerConfig.DEFAULT_QUIET_HOURS_ENABLED);
    }

    public void setQuietHoursEnabled(boolean enabled) {
        prefs.edit().putBoolean(QUIET_ENABLED, enabled).apply();
    }

    /** Minutes after midnight, e.g. 1320 = 22:00. */
    public int getQuietStartMinute() {
        return prefs.getInt(QUIET_START, TriggerConfig.DEFAULT_QUIET_START_HOUR * 60);
    }

    /** Minutes after midnight, e.g. 420 = 07:00. */
    public int getQuietEndMinute() {
        return prefs.getInt(QUIET_END, TriggerConfig.DEFAULT_QUIET_END_HOUR * 60);
    }

    /** E.g. setQuietHours(1 * 60, 9 * 60) = 01:00 – 09:00 (while studying late). */
    public void setQuietHours(int startMinute, int endMinute) {
        prefs.edit().putInt(QUIET_START, startMinute).putInt(QUIET_END, endMinute).apply();
    }

    // ---------------------------------------------------------------- monitoring on/off

    /**
     * The user's own on/off switch for the whole quiz monitoring (default: on).
     * False after "Stop" in the service notification or the switch in Settings; the service
     * is then NOT restarted by the app opening or by the phone rebooting.
     */
    public boolean isMonitoringEnabled() {
        return prefs.getBoolean(MONITORING, true);
    }

    public void setMonitoringEnabled(boolean enabled) {
        prefs.edit().putBoolean(MONITORING, enabled).apply();
    }

    // ---------------------------------------------------------------- daily goal

    /** Questions the user wants to answer per day (Home shows the progress towards it). */
    public int getDailyGoal() {
        return prefs.getInt(DAILY_GOAL, TriggerConfig.DEFAULT_DAILY_GOAL);
    }

    public void setDailyGoal(int goal) {
        int clamped = Math.max(TriggerConfig.MIN_DAILY_GOAL, Math.min(TriggerConfig.MAX_DAILY_GOAL, goal));
        prefs.edit().putInt(DAILY_GOAL, clamped).apply();
    }

    // ---------------------------------------------------------------- sets of questions

    /** How many questions come one after another during a break (BreakDetector). */
    public int getQuestionsPerSet() {
        return prefs.getInt(QUESTIONS_PER_SET, TriggerConfig.DEFAULT_QUESTIONS_PER_SET);
    }

    public void setQuestionsPerSet(int count) {
        int clamped = Math.max(TriggerConfig.MIN_QUESTIONS_PER_SET,
                Math.min(TriggerConfig.MAX_QUESTIONS_PER_SET, count));
        prefs.edit().putInt(QUESTIONS_PER_SET, clamped).apply();
    }

    /** Pause after a finished set (or after "bad moment") before the next set, in minutes. */
    public int getMinutesBetweenSets() {
        return prefs.getInt(MINUTES_BETWEEN_SETS, TriggerConfig.DEFAULT_MINUTES_BETWEEN_SETS);
    }

    public void setMinutesBetweenSets(int minutes) {
        prefs.edit().putInt(MINUTES_BETWEEN_SETS, Math.max(1, minutes)).apply();
    }

    /** One step up (+1) or down (−1) in TriggerConfig.PAUSE_CHOICES_MINUTES (used by the − / + buttons). */
    public void stepMinutesBetweenSets(int direction) {
        int[] choices = TriggerConfig.PAUSE_CHOICES_MINUTES;
        int current = getMinutesBetweenSets();
        int index = 0;                                       // the closest choice to the saved value
        for (int i = 1; i < choices.length; i++) {
            if (Math.abs(choices[i] - current) < Math.abs(choices[index] - current)) index = i;
        }
        index = Math.max(0, Math.min(choices.length - 1, index + direction));
        setMinutesBetweenSets(choices[index]);
    }

    // ---------------------------------------------------------------- first-run guide

    /** False until the user finished (or skipped) the guide shown at the first start. */
    public boolean isOnboardingDone() {
        return prefs.getBoolean(ONBOARDING_DONE, false);
    }

    public void setOnboardingDone(boolean done) {
        prefs.edit().putBoolean(ONBOARDING_DONE, done).apply();
    }

    // ---------------------------------------------------------------- calendar

    public boolean isCalendarEnabled() {
        return prefs.getBoolean(CALENDAR_ENABLED, TriggerConfig.DEFAULT_CALENDAR_ENABLED);
    }

    public void setCalendarEnabled(boolean enabled) {
        prefs.edit().putBoolean(CALENDAR_ENABLED, enabled).apply();
    }

    /** Ids of the calendars that count as "busy". Empty = all calendars on the phone. */
    public Set<Long> getCalendarIds() {
        Set<Long> ids = new HashSet<>();
        for (String id : prefs.getStringSet(CALENDAR_IDS, new HashSet<>())) {
            ids.add(Long.parseLong(id));
        }
        return ids;
    }

    public void setCalendarIds(Set<Long> calendarIds) {
        Set<String> ids = new HashSet<>();
        for (Long id : calendarIds) ids.add(String.valueOf(id));
        prefs.edit().putStringSet(CALENDAR_IDS, ids).apply();
    }
}
