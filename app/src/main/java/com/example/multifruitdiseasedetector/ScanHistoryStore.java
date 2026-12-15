package com.example.multifruitdiseasedetector;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Device-local history. Photos are not persisted. */
final class ScanHistoryStore extends SQLiteOpenHelper {
    static final class ScanRecord {
        final long id;
        final String date, cropId, diseaseId, diseaseName, severity, symptoms;
        ScanRecord(long id, String date, String cropId, String diseaseId, String diseaseName,
                   String severity, String symptoms) {
            this.id = id; this.date = date; this.cropId = cropId; this.diseaseId = diseaseId;
            this.diseaseName = diseaseName; this.severity = severity; this.symptoms = symptoms;
        }
        List<String> symptomIds() {
            List<String> result = new ArrayList<>();
            if (symptoms == null || symptoms.isEmpty()) return result;
            for (String item : symptoms.split(",")) if (!item.trim().isEmpty()) result.add(item.trim());
            return result;
        }
    }

    ScanHistoryStore(Context context) { super(context, "fruit_doctor.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE scans (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at TEXT NOT NULL, " +
                "crop_id TEXT NOT NULL, disease_id TEXT, disease_name TEXT NOT NULL, severity TEXT NOT NULL, symptoms TEXT NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the first local schema; future migrations should preserve farm records.
    }

    long save(SymptomGuideEngine.Diagnosis result, List<String> selectedIds) {
        ContentValues values = new ContentValues();
        values.put("created_at", new SimpleDateFormat("dd MMM yyyy · h:mm a", Locale.getDefault()).format(new Date()));
        values.put("crop_id", result.cropId);
        values.put("disease_id", result.primary == null ? null : result.primary.id);
        values.put("disease_name", result.primary == null ? "No close symptom match" : result.primary.name);
        values.put("severity", result.severity);
        StringBuilder joined = new StringBuilder();
        for (String item : selectedIds) {
            if (joined.length() > 0) joined.append(',');
            joined.append(item);
        }
        values.put("symptoms", joined.toString());
        return getWritableDatabase().insert("scans", null, values);
    }

    List<ScanRecord> recent(int limit) {
        List<ScanRecord> records = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("scans",
                new String[]{"id", "created_at", "crop_id", "disease_id", "disease_name", "severity", "symptoms"},
                null, null, null, null, "id DESC", String.valueOf(limit))) {
            while (cursor.moveToNext()) {
                records.add(new ScanRecord(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.isNull(3) ? null : cursor.getString(3), cursor.getString(4),
                        cursor.getString(5), cursor.getString(6)));
            }
        }
        return records;
    }

    int count() {
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM scans", null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    void clear() { getWritableDatabase().delete("scans", null, null); }
}
