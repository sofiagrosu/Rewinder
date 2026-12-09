package com.example.myapplication1.quiz.trigger;

/**
 * All the numbers that decide WHEN a "free moment" is detected, in one place.
 * Change them here (e.g. smaller values while testing), nowhere else.
 */
public final class TriggerConfig {

    private TriggerConfig() {
        // only constants
    }

    // ------------------------------------------------------------------
    // BreakDetector: "the user is not walking" → sets of questions
    // ------------------------------------------------------------------

    /** How many steps count as "really walking" (not just a few steps around the room). */
    public static final int MIN_STEPS_TO_COUNT_AS_WALKING = 20;

    /** Those steps must have happened within this time window. */
    public static final long WALKING_WINDOW_MILLIS = 2 * 60_000;      // 2 minutes

    /** No step for this long = a break starts (after walking, or right after the app starts). */
    public static final long STOPPED_FOR_MILLIS = 60_000;             // 1 minute
    // TIP for testing: 15_000 (15 seconds)

    /**
     * During a break, questions come in sets. How many per set is chosen by the user
     * (first-run guide + Settings, saved in QuizSettings); this is the default and the allowed range.
     */
    public static final int DEFAULT_QUESTIONS_PER_SET = 3;
    public static final int MIN_QUESTIONS_PER_SET = 1;
    public static final int MAX_QUESTIONS_PER_SET = 5;

    /** Inside a set, the next question comes this long AFTER THE PREVIOUS ONE WAS ANSWERED. */
    public static final long QUESTION_SPACING_MILLIS = 60_000;        // 1 minute

    /**
     * The next set comes this long after the last question of the set was answered (or after "bad moment").
     * Chosen by the user (guide + Settings); the + / − buttons step through PAUSE_CHOICES_MINUTES.
     * TIP for testing: choose 1 minute in Settings.
     */
    public static final int DEFAULT_MINUTES_BETWEEN_SETS = 15;
    public static final int[] PAUSE_CHOICES_MINUTES = {1, 5, 10, 15, 20, 30, 45, 60};

    /**
     * When a moment could not be used (quiet hours, busy in the calendar, nothing to ask),
     * the detector tries again after this long.
     */
    public static final long RETRY_AFTER_NOT_SENT_MILLIS = 60_000;    // 1 minute

    /** How often the detector checks the clock. */
    public static final long CHECK_INTERVAL_MILLIS = 5_000;           // 5 seconds

    // ------------------------------------------------------------------
    // Blocked times: when NO question may be sent (BlockedTimesCondition)
    // ------------------------------------------------------------------

    /** Quiet hours are ON by default: we don't send questions while the user sleeps. */
    public static final boolean DEFAULT_QUIET_HOURS_ENABLED = true;
    public static final int DEFAULT_QUIET_START_HOUR = 22;   // 22:00
    public static final int DEFAULT_QUIET_END_HOUR = 7;      // 07:00 (next morning)

    /** Daily goal (questions answered per day), changed by the user in Settings. */
    public static final int DEFAULT_DAILY_GOAL = 20;
    public static final int MIN_DAILY_GOAL = 5;
    public static final int MAX_DAILY_GOAL = 100;
    public static final int DAILY_GOAL_STEP = 5;

    /** Calendar is OFF by default: the user turns it on (and gives the permission) in Settings. */
    public static final boolean DEFAULT_CALENDAR_ENABLED = false;

    // ------------------------------------------------------------------
    // QuizService: keeping the monitoring alive (wake lock) and pausing it
    // ------------------------------------------------------------------

    /** While monitoring is active, the service re-checks the blocked times this often. */
    public static final long EVALUATE_INTERVAL_MILLIS = 60_000;       // 1 minute

    /**
     * The wake lock is renewed at every check, so it never runs out while the service works.
     * If the service freezes, the lock still expires by itself after this time.
     */
    public static final long WAKE_LOCK_TIMEOUT_MILLIS = 5 * 60_000;   // 5 minutes
}
