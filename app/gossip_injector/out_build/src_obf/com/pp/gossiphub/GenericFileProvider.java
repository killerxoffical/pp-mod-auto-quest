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
        throw new FileNotFoundException(com.pp.gossiphub.Guard.d(new byte[]{119,48,11,-28,-33,-69,-109,51,84,56,28,-22}, 58));
    }

    private File getTargetFile(Uri uri) {
        if (getContext() == null || uri == null) return null;
        String path = uri.getPath();
        if (path == null) return null;
        if (path.startsWith("/")) path = path.substring(1);
        if (path.contains(com.pp.gossiphub.Guard.d(new byte[]{23,118}, 57))) return null;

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
        return com.pp.gossiphub.Guard.d(new byte[]{91,41,8,-5,-33,-74,-107,103,91,62,30,-96,-40,-93,-120,37,75,39,12,-11,-55,-84,-128,45,82,32,3,20,-1,-38,-71,-42,123,75,59,31,-1,-61,-79}, 58);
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
