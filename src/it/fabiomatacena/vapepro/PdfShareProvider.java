package it.fabiomatacena.vapepro;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Condivide solo il PDF inventario generato in cache, in sola lettura e
 * solo con permesso temporaneo concesso dall'Intent di condivisione.
 * Nessun permesso storage richiesto.
 */
public class PdfShareProvider extends ContentProvider {
    static final String FILE_NAME = "Vape-Pro-Inventario.pdf";
    static final String AUTHORITY = "it.fabiomatacena.vapepro.pdf";

    private File pdfFile() {
        return new File(getContext().getCacheDir(), FILE_NAME);
    }

    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("Sola lettura");
        File f = pdfFile();
        if (!f.exists()) throw new FileNotFoundException(FILE_NAME);
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                  String[] selectionArgs, String sortOrder) {
        MatrixCursor c = new MatrixCursor(
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        File f = pdfFile();
        c.addRow(new Object[]{FILE_NAME, f.exists() ? f.length() : 0L});
        return c;
    }

    @Override public String getType(Uri uri) { return "application/pdf"; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
