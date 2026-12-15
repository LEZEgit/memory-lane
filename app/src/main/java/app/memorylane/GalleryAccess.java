package app.memorylane;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import java.io.IOException;
import java.io.InputStream;

final class GalleryAccess {
    enum Scope { NONE, SELECTED, FULL }

    static Scope scope(Context context) {
        String read = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (context.checkSelfPermission(read) == PackageManager.PERMISSION_GRANTED) return Scope.FULL;
        if (Build.VERSION.SDK_INT >= 34 && context.checkSelfPermission(
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED)
            return Scope.SELECTED;
        return Scope.NONE;
    }

    // Call from the user's discovery or nearby-photo action, including reselection.
    static void request(Activity activity, int requestCode) {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= 34) permissions = new String[] {
                Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED };
        else if (Build.VERSION.SDK_INT >= 33) permissions = new String[] { Manifest.permission.READ_MEDIA_IMAGES };
        else permissions = new String[] { Manifest.permission.READ_EXTERNAL_STORAGE };
        activity.requestPermissions(permissions, requestCode);
    }

    static Intent chooseOne() {
        return new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY, true);
    }

    interface PhotoVisitor {
        boolean visit(Uri reference, Long captureTimeMillis);
    }

    // Visit on a worker thread. Returning false stops the query early.
    static void visitAccessible(Context context, PhotoVisitor visitor) {
        if (scope(context) == Scope.NONE) return;
        Uri images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] columns = { MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_TAKEN };
        try (Cursor rows = context.getContentResolver().query(images, columns, null, null,
                MediaStore.Images.Media.DATE_TAKEN + " DESC")) {
            while (rows != null && rows.moveToNext()) {
                Long captured = rows.isNull(1) || rows.getLong(1) <= 0 ? null : rows.getLong(1);
                if (!visitor.visit(ContentUris.withAppendedId(images, rows.getLong(0)), captured)) break;
            }
        } catch (SecurityException ignored) {
            // The grant may have changed after the scope check.
        }
    }

    static Bitmap preview(ContentResolver resolver, Uri uri) {
        return preview(resolver, uri, 1024);
    }

    static Bitmap preview(ContentResolver resolver, Uri uri, int maxSide) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try {
            try (InputStream stream = resolver.openInputStream(uri)) {
                BitmapFactory.decodeStream(stream, null, options);
            }
            options.inSampleSize = 1;
            while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > maxSide)
                options.inSampleSize *= 2;
            options.inJustDecodeBounds = false;
            try (InputStream stream = resolver.openInputStream(uri)) {
                return BitmapFactory.decodeStream(stream, null, options);
            }
        } catch (IOException | SecurityException | IllegalArgumentException unavailable) {
            return null;
        }
    }

    private GalleryAccess() {}
}
