package com.example.myapplication1.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.myapplication1.data.AnswerRecord;
import com.example.myapplication1.data.MomentFeedback;
import com.example.myapplication1.data.Question;
import com.example.myapplication1.data.SampleData;
import com.example.myapplication1.data.Subject;

import java.time.ZoneId;
import java.util.List;

/**
 * Creates and opens the local database file "rewinder.db" (stored on the phone, survives
 * when Android kills the app). Uses plain SQLite from the Android SDK: no extra library,
 * no change in build.gradle.
 *
 * Tables (see Rows for the columns):
 *   subjects, questions, answers (history), moment_feedback, question_progress (Leitner box etc.)
 *
 * The database starts EMPTY: every user builds their own subjects (Upload material → Review).
 * For a demo (lab presentation) set SEED_SAMPLE_DATA = true: then the first run fills it with
 * SampleData (4 subjects, 32 questions) so that every screen has something to show.
 */
public final class RewinderDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "rewinder.db";

    /**
     * Raise this number when you change the tables below. Then onUpgrade() runs.
     * For now onUpgrade simply deletes everything and starts again (fine while developing).
     */
    private static final int DB_VERSION = 3;   // 2: added the ignored_questions table
                                               // 3: sample subjects removed (each user has their own)

    /**
     * false = the app starts with NO subjects/questions (real use: each user uploads their own).
     * true  = first run inserts SampleData (demo). Only matters when the database file is created.
     */
    public static final boolean SEED_SAMPLE_DATA = false;

    /**
     * true  = on first launch, also insert a made-up answer history for the last 7 days,
     *         so Home and Stats look alive (good for the lab presentation).
     * false = start with an EMPTY history (real use: stats start from zero).
     * Used only together with SEED_SAMPLE_DATA = true (the history is about the sample questions).
     * Only matters when the database file is created. To apply a change: uninstall the app
     * (or Settings > Apps > Rewinder > Storage > Clear data) and run again.
     */
    public static final boolean SEED_DEMO_HISTORY = true;

    private static RewinderDbHelper instance;

    /** One single helper for the whole app (SQLite wants one connection owner). */
    public static synchronized RewinderDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new RewinderDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private RewinderDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + Rows.SUBJECTS + " ("
                + "id INTEGER PRIMARY KEY, "
                + "name TEXT NOT NULL, "
                + "topic TEXT, "
                + "exam_date TEXT)");                       // "2026-11-12" or NULL

        db.execSQL("CREATE TABLE " + Rows.QUESTIONS + " ("
                + "id INTEGER PRIMARY KEY, "
                + "subject_id INTEGER NOT NULL, "
                + "text TEXT NOT NULL, "
                + "option1 TEXT NOT NULL, "
                + "option2 TEXT NOT NULL, "
                + "option3 TEXT, "                          // NULL for true/false
                + "correct_option INTEGER NOT NULL, "
                + "explanation TEXT)");
        db.execSQL("CREATE INDEX idx_questions_subject ON " + Rows.QUESTIONS + "(subject_id)");

        // History. No link to questions on purpose: if a question is deleted,
        // the old answers stay, so the statistics do not change.
        db.execSQL("CREATE TABLE " + Rows.ANSWERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "question_id INTEGER NOT NULL, "
                + "subject_id INTEGER NOT NULL, "
                + "timestamp INTEGER NOT NULL, "
                + "chosen_option INTEGER NOT NULL, "
                + "correct INTEGER NOT NULL)");             // 0 or 1
        db.execSQL("CREATE INDEX idx_answers_time ON " + Rows.ANSWERS + "(timestamp)");

        db.execSQL("CREATE TABLE " + Rows.FEEDBACK + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "timestamp INTEGER NOT NULL, "
                + "good INTEGER NOT NULL)");                // 0 or 1
        db.execSQL("CREATE INDEX idx_feedback_time ON " + Rows.FEEDBACK + "(timestamp)");

        db.execSQL("CREATE TABLE " + Rows.PROGRESS + " ("
                + "question_id INTEGER PRIMARY KEY, "
                + "box INTEGER NOT NULL, "
                + "last_shown_at INTEGER NOT NULL, "
                + "last_answered_at INTEGER NOT NULL, "
                + "times_correct INTEGER NOT NULL, "
                + "times_wrong INTEGER NOT NULL)");

        createIgnoredTable(db);

        seed(db);
    }

    /** Questions that were sent but never answered (kept apart from answers: not "wrong"). */
    private static void createIgnoredTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + Rows.IGNORED + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "question_id INTEGER NOT NULL, "
                + "subject_id INTEGER NOT NULL, "
                + "timestamp INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_ignored_time ON " + Rows.IGNORED + "(timestamp)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion == 1 || oldVersion == 2) {
            // 1 -> 2: only a new table, so the user's data is kept
            if (oldVersion == 1) createIgnoredTable(db);
            // 2 -> 3: the sample subjects inserted at the first run are removed, the user's own stay
            if (!SEED_SAMPLE_DATA) removeSampleData(db);
            return;
        }
        // Any other version: development shortcut, delete everything and create it again.
        db.execSQL("DROP TABLE IF EXISTS " + Rows.IGNORED);
        db.execSQL("DROP TABLE IF EXISTS " + Rows.PROGRESS);
        db.execSQL("DROP TABLE IF EXISTS " + Rows.FEEDBACK);
        db.execSQL("DROP TABLE IF EXISTS " + Rows.ANSWERS);
        db.execSQL("DROP TABLE IF EXISTS " + Rows.QUESTIONS);
        db.execSQL("DROP TABLE IF EXISTS " + Rows.SUBJECTS);
        onCreate(db);
    }

    /**
     * Deletes the SampleData subjects with all their questions, answers, progress and ignored
     * records, plus the demo "good moment" feedback. The user's own subjects always have higher
     * ids (nextSubjectId = biggest id + 1), so they are not touched.
     */
    private static void removeSampleData(SQLiteDatabase db) {
        StringBuilder ids = new StringBuilder();
        for (Subject s : SampleData.subjects()) {
            if (ids.length() > 0) ids.append(',');
            ids.append(s.getId());
        }
        String inSample = "subject_id IN (" + ids + ")";
        db.delete(Rows.ANSWERS, inSample, null);
        db.delete(Rows.IGNORED, inSample, null);
        db.delete(Rows.QUESTIONS, inSample, null);
        db.delete(Rows.SUBJECTS, "id IN (" + ids + ")", null);
        // progress has only question_id: keep the rows whose question still exists
        db.delete(Rows.PROGRESS, "question_id NOT IN (SELECT id FROM " + Rows.QUESTIONS + ")", null);
        // the feedback has no subject; the rows inserted by the demo can't be told apart from real ones
        db.delete(Rows.FEEDBACK, null, null);
    }

    /** Fills the new, empty database. Runs inside the transaction Android opens for onCreate. */
    private void seed(SQLiteDatabase db) {
        if (!SEED_SAMPLE_DATA) return;   // real use: start empty
        List<Question> questions = SampleData.questions();

        for (Subject s : SampleData.subjects()) {
            db.insertOrThrow(Rows.SUBJECTS, null, Rows.values(s));
        }
        for (Question q : questions) {
            db.insertOrThrow(Rows.QUESTIONS, null, Rows.values(q));
        }

        if (SEED_DEMO_HISTORY) {
            long now = System.currentTimeMillis();
            for (AnswerRecord a : SampleData.answerHistory(questions, now, ZoneId.systemDefault())) {
                db.insertOrThrow(Rows.ANSWERS, null, Rows.values(a));
            }
            // demo: roughly every 6th answer has an ignored question 25 minutes before it
            List<AnswerRecord> history = SampleData.answerHistory(questions, now, ZoneId.systemDefault());
            for (int i = 0; i < history.size(); i += 6) {
                AnswerRecord a = history.get(i);
                db.insertOrThrow(Rows.IGNORED, null, Rows.values(
                        new com.example.myapplication1.data.IgnoredRecord(
                                a.getQuestionId(), a.getSubjectId(),
                                a.getTimestampMillis() - 25 * 60_000L)));
            }
            for (MomentFeedback f : SampleData.momentFeedback(now)) {
                db.insertOrThrow(Rows.FEEDBACK, null, Rows.values(f));
            }
        }
    }
}
