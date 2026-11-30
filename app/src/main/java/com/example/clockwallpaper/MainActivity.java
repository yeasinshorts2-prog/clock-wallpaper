package com.example.clockwallpaper;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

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
        box.addView(save, -1, -2);
        box.addView(set, -1, -2);
        setContentView(box);
    }
}
