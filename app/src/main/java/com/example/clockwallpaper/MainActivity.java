package com.example.clockwallpaper;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.io.*;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences prefs = getSharedPreferences("clock", MODE_PRIVATE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(60, 60, 60, 60);

        EditText name = new EditText(this);
        name.setHint("Apnar nam likhun");
        name.setSingleLine(true);
        name.setText(prefs.getString("name", ""));

        Spinner font = new Spinner(this);
        font.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Cursive", "Casual", "Serif Italic", "Bold"}));
        font.setSelection(prefs.getInt("font", 0));

        Button photo = new Button(this);
        photo.setText("Choose photo");
        photo.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(i, 1);
        });

        Button remove = new Button(this);
        remove.setText("Remove photo");
        remove.setOnClickListener(v -> {
            new File(getFilesDir(), "photo.jpg").delete();
            Toast.makeText(this, "Photo removed", Toast.LENGTH_SHORT).show();
        });

        // photo visibility slider
        TextView label = new TextView(this);
        SeekBar slider = new SeekBar(this);
        slider.setMax(100);
        slider.setProgress(prefs.getInt("visibility", 20));
        label.setText("Photo visibility: " + slider.getProgress() + "%");
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int value, boolean user) {
                label.setText("Photo visibility: " + value + "%");
                prefs.edit().putInt("visibility", value).apply();
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {}

            @Override
            public void onStopTrackingTouch(SeekBar s) {}
        });

        Button save = new Button(this);
        save.setText("Save");
        save.setOnClickListener(v -> {
            prefs.edit()
                    .putString("name", name.getText().toString().trim())
                    .putInt("font", font.getSelectedItemPosition())
                    .apply();
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        });

        Button set = new Button(this);
        set.setText("Set wallpaper");
        set.setOnClickListener(v -> {
            save.performClick();
            Intent i = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, ClockService.class));
            startActivity(i);
        });

        box.addView(name, -1, -2);
        box.addView(font, -1, -2);
        box.addView(photo, -1, -2);
        box.addView(remove, -1, -2);
        box.addView(label, -1, -2);
        box.addView(slider, -1, -2);
        box.addView(save, -1, -2);
        box.addView(set, -1, -2);
        setContentView(box);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 1 || result != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        new Thread(() -> {
            String message = "Photo saved";
            try {
                savePhoto(uri);
            } catch (Exception e) {
                message = "Photo add kora jayni";
            }
            String text = message;
            runOnUiThread(() ->
                    Toast.makeText(this, text, Toast.LENGTH_SHORT).show());
        }).start();
    }

    private void savePhoto(Uri uri) throws IOException {
        // read size first, then load a smaller copy
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 2048) {
            o.inSampleSize *= 2;
        }
        o.inJustDecodeBounds = false;
        Bitmap bmp;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, o);
        }
        if (bmp == null) throw new IOException("Not an image");

        // fix rotated camera photos
        Matrix m = new Matrix();
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            int way = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, 1);
            if (way == ExifInterface.ORIENTATION_ROTATE_90) m.postRotate(90);
            if (way == ExifInterface.ORIENTATION_ROTATE_180) m.postRotate(180);
            if (way == ExifInterface.ORIENTATION_ROTATE_270) m.postRotate(270);
        }
        bmp = Bitmap.createBitmap(bmp, 0, 0,
                bmp.getWidth(), bmp.getHeight(), m, true);

        File temp = new File(getFilesDir(), "photo.tmp");
        try (OutputStream out = new FileOutputStream(temp)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }
        if (!temp.renameTo(new File(getFilesDir(), "photo.jpg"))) {
            throw new IOException("Save failed");
        }
    }
}
