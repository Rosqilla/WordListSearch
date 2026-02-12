/*
 * Copyright (C) Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.example.wordlistsql;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

/**
 * Database helper class for WordList app.
 * Manages database creation and version management.
 */
public class WordListOpenHelper extends SQLiteOpenHelper {

    private static final String TAG = WordListOpenHelper.class.getSimpleName();

    // Database constants
    private static final String DATABASE_NAME = "wordlist.db";
    private static final int DATABASE_VERSION = 1;

    // Table and column names
    public static final String WORD_LIST_TABLE = "word_entries";
    public static final String KEY_ID = "_id";
    public static final String KEY_WORD = "word";

    // Database references
    private SQLiteDatabase mReadableDB;
    private SQLiteDatabase mWritableDB;

    public WordListOpenHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create table
        String CREATE_WORD_TABLE = "CREATE TABLE " + WORD_LIST_TABLE + " (" +
                KEY_ID + " INTEGER PRIMARY KEY, " +
                KEY_WORD + " TEXT NOT NULL);";

        db.execSQL(CREATE_WORD_TABLE);
        Log.d(TAG, "Database created");

        // Insert seed data
        fillDatabaseWithData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.w(TAG, "Upgrading database from version " + oldVersion + " to " +
                newVersion + ", which will destroy all old data");

        db.execSQL("DROP TABLE IF EXISTS " + WORD_LIST_TABLE);
        onCreate(db);
    }

    /**
     * Fills the database with initial test data.
     */
    private void fillDatabaseWithData(SQLiteDatabase db) {
        String[] words = {"Android", "Adapter", "ListView", "RecyclerView", "SQLite",
                "Database", "Activity", "Fragment", "Service", "Intent",
                "ContentProvider", "BroadcastReceiver", "AsyncTask", "Thread",
                "Handler", "Looper", "Context", "View", "ViewGroup", "Layout"};

        ContentValues values = new ContentValues();
        for (String word : words) {
            values.put(KEY_WORD, word);
            db.insert(WORD_LIST_TABLE, null, values);
        }
        Log.d(TAG, "Database filled with seed data");
    }

    /**
     * Queries the database for the word at the given position.
     * @param position The position of the word to retrieve
     * @return WordItem object containing the id and word
     */
    public WordItem query(int position) {
        String query = "SELECT * FROM " + WORD_LIST_TABLE + " LIMIT 1 OFFSET ?";
        Cursor cursor = null;
        WordItem wordItem = null;

        try {
            if (mReadableDB == null) {
                mReadableDB = getReadableDatabase();
            }

            cursor = mReadableDB.rawQuery(query, new String[]{String.valueOf(position)});

            if (cursor != null && cursor.moveToFirst()) {
                int idIndex = cursor.getColumnIndex(KEY_ID);
                int wordIndex = cursor.getColumnIndex(KEY_WORD);

                int id = cursor.getInt(idIndex);
                String word = cursor.getString(wordIndex);

                wordItem = new WordItem(id, word);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error querying database", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return wordItem;
    }

    /**
     * Inserts a new word into the database.
     * @param word The word to insert
     * @return The id of the newly inserted word, or -1 on error
     */
    public long insert(String word) {
        long newId = -1;

        try {
            if (mWritableDB == null) {
                mWritableDB = getWritableDatabase();
            }

            ContentValues values = new ContentValues();
            values.put(KEY_WORD, word);

            newId = mWritableDB.insert(WORD_LIST_TABLE, null, values);
            Log.d(TAG, "Word inserted with id: " + newId);
        } catch (Exception e) {
            Log.e(TAG, "Error inserting word", e);
        }

        return newId;
    }

    /**
     * Deletes a word from the database.
     * @param id The id of the word to delete
     * @return The number of rows deleted
     */
    public int delete(int id) {
        int deleted = 0;

        try {
            if (mWritableDB == null) {
                mWritableDB = getWritableDatabase();
            }

            deleted = mWritableDB.delete(WORD_LIST_TABLE,
                    KEY_ID + " = ?",
                    new String[]{String.valueOf(id)});

            Log.d(TAG, "Rows deleted: " + deleted);
        } catch (Exception e) {
            Log.e(TAG, "Error deleting word", e);
        }

        return deleted;
    }

    /**
     * Updates a word in the database.
     * @param id The id of the word to update
     * @param word The new word value
     * @return -1 on error, 0 if no rows updated, 1 on success
     */
    public int update(int id, String word) {
        int updated = -1;

        try {
            if (mWritableDB == null) {
                mWritableDB = getWritableDatabase();
            }

            ContentValues values = new ContentValues();
            values.put(KEY_WORD, word);

            updated = mWritableDB.update(WORD_LIST_TABLE,
                    values,
                    KEY_ID + " = ?",
                    new String[]{String.valueOf(id)});

            Log.d(TAG, "Rows updated: " + updated);
        } catch (Exception e) {
            Log.e(TAG, "Error updating word", e);
            updated = -1;
        }

        return updated;
    }

    /**
     * Returns the total number of entries in the database.
     * @return The count of entries
     */
    public long count() {
        if (mReadableDB == null) {
            mReadableDB = getReadableDatabase();
        }

        return DatabaseUtils.queryNumEntries(mReadableDB, WORD_LIST_TABLE);
    }

    /**
     * Searches for words matching the search string.
     * @param searchString The string to search for
     * @return Cursor with the results
     */
    public Cursor search(String searchString) {
        String[] columns = {KEY_WORD};
        String selection = KEY_WORD + " LIKE ?";
        String[] selectionArgs = {"%" + searchString + "%"};

        Cursor cursor = null;

        try {
            if (mReadableDB == null) {
                mReadableDB = getReadableDatabase();
            }

            cursor = mReadableDB.query(WORD_LIST_TABLE,
                    columns,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    null);

            Log.d(TAG, "Search found " + (cursor != null ? cursor.getCount() : 0) + " results");
        } catch (Exception e) {
            Log.e(TAG, "Error searching database", e);
        }

        return cursor;
    }
}

