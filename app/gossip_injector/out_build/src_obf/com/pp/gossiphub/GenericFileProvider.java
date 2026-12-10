package com.pp.gossiphub;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

public class GenericFileProvider extends ContentProvider {
    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = getTargetFile(uri);
        if (file != null && file.exists()) {
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        }
        throw new FileNotFoundException(com.pp.gossiphub.Guard.d(new byte[]{111,40,19,12,-9,-45,-69,-37,124,80,52,18}, 34));
    }

    private File getTargetFile(Uri uri) {
        if (getContext() == null || uri == null) return null;
        String path = uri.getPath();
        if (path == null) return null;
        if (path.startsWith("/")) path = path.substring(1);
        if (path.contains(com.pp.gossiphub.Guard.d(new byte[]{-88,-117}, 134))) return null;

        File ext = getContext().getExternalFilesDir(null);
        if (ext != null) {
            File f = new File(ext, path);
            if (f.exists()) return f;
        }
        File f2 = new File(getContext().getCacheDir(), path);
        if (f2.exists()) return f2;
        File f3 = new File(getContext().getFilesDir(), path);
        return f3.exists() ? f3 : null;
    }

    @Override
    public String getType(Uri uri) {
        return com.pp.gossiphub.Guard.d(new byte[]{-41,-91,-124,127,91,50,17,-5,-57,-94,-126,36,92,39,12,-87,-57,-85,-128,113,77,40,4,81,-18,-36,-65,-112,123,94,61,90,-9,-57,-73,-101,123,71,53}, 182);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File file = getTargetFile(uri);
        if (file == null || !file.exists()) return null;
        String[] cols = projection != null ? projection : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(cols);
        MatrixCursor.RowBuilder row = cursor.newRow();
        for (String col : cols) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) row.add(file.getName());
            else if (OpenableColumns.SIZE.equals(col)) row.add(file.length());
            else row.add(null);
        }
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) { return null; }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
