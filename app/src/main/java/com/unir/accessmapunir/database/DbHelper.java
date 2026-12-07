package com.unir.accessmapunir.database;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.Nullable;

import com.unir.accessmapunir.model.Ponto;

import java.util.ArrayList;
import java.util.List;

public class DbHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "chamadas.db";
    private static final int DATABASE_VERSION = 2;

    public DbHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + DbContract.TABLE_NAME +
                "(id INTEGER PRIMARY KEY AUTOINCREMENT," +
                DbContract.MARKER_TITLE + " text," +
                DbContract.MARKER_CATEGORY + " text," +
                DbContract.MARKER_DESC + " text," +
                DbContract.MARKER_LATITUDE + " real," +
                DbContract.MARKER_LONGITUDE + " real);";

        try {
            db.execSQL(sql);
            Log.i("DB", "Tabela criada com sucesso");
        } catch (Exception e) {
            Log.i("DB", "Erro ao criar tabela");
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        String sql = "DROP TABLE IF EXISTS " + DbContract.TABLE_NAME + ";";

        try {
            db.execSQL(sql);
            onCreate(db);
            Log.i("DB", "Tabela atualizada com sucesso");
        } catch (Exception e) {
            Log.i("DB", "Erro ao atualizar tabela");
        }
    }

    public long addPonto (Ponto ponto, SQLiteDatabase db){
        ContentValues values = new ContentValues();
        values.put(DbContract.MARKER_TITLE, ponto.getTitulo());
        values.put(DbContract.MARKER_CATEGORY, ponto.getCat());
        values.put(DbContract.MARKER_DESC, ponto.getDesc());
        values.put(DbContract.MARKER_LATITUDE, ponto.getLat());
        values.put(DbContract.MARKER_LONGITUDE, ponto.getLng());

        return db.insert(DbContract.TABLE_NAME, null, values);
    }

    public Cursor readPontos (SQLiteDatabase db) {
        String [] projection = {
                "id",
                DbContract.MARKER_TITLE,
                DbContract.MARKER_CATEGORY,
                DbContract.MARKER_DESC,
                DbContract.MARKER_LATITUDE,
                DbContract.MARKER_LONGITUDE
        };
        return db.query(
                DbContract.TABLE_NAME,
                projection,
                null, null, null, null, null
        );
    }

    public int deletePonto(long id, SQLiteDatabase db) {
        return db.delete(DbContract.TABLE_NAME, "id=?", new String[]{String.valueOf(id)});
    }

    public List<Ponto> porCategoria(String categoria, SQLiteDatabase db) {
        Cursor cursor;
        if (categoria.equalsIgnoreCase("todos")) {
            cursor = db.rawQuery(
                    "SELECT * FROM " + DbContract.TABLE_NAME, null
            );
        } else {
            cursor = db.rawQuery(
                    "SELECT * FROM " + DbContract.TABLE_NAME +
                            " WHERE " + DbContract.MARKER_CATEGORY + " = ?",
                    new String[]{categoria}
            );
        }

        List<Ponto> list = new ArrayList<>();
        if (cursor.getCount()>0) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range") String title = cursor.getString(cursor.getColumnIndex(DbContract.MARKER_TITLE));
                @SuppressLint("Range") int id = cursor.getInt(cursor.getColumnIndex("id"));
                @SuppressLint("Range") String cat = cursor.getString(cursor.getColumnIndex(DbContract.MARKER_CATEGORY));
                @SuppressLint("Range") String desc = cursor.getString(cursor.getColumnIndex(DbContract.MARKER_DESC));
                @SuppressLint("Range") double lat = cursor.getDouble(cursor.getColumnIndex(DbContract.MARKER_LATITUDE));
                @SuppressLint("Range") double lng = cursor.getDouble(cursor.getColumnIndex(DbContract.MARKER_LONGITUDE));


                list.add(new Ponto(id, title, desc, cat, lat, lng));
            }
        }
        cursor.close();

        return list;
    }
}