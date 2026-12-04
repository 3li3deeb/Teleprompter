package com.ali.teleprompter;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText etScript;
    private SeekBar seekSpeed, seekFontSize;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etScript = findViewById(R.id.etScript);
        seekSpeed = findViewById(R.id.seekSpeed);
        seekFontSize = findViewById(R.id.seekFontSize);
        Button btnStart = findViewById(R.id.btnStart);

        btnStart.setOnClickListener(v -> {
            String text = etScript.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, "الرجاء كتابة النص أولاً", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "يرجى تفعيل صلاحية الظهور فوق التطبيقات", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, 100);
            } else {
                startFloatingTeleprompter(text);
            }
        });
    }

    private void startFloatingTeleprompter(String text) {
        Intent serviceIntent = new Intent(this, FloatingService.class);
        serviceIntent.putExtra("SCRIPT_TEXT", text);
        serviceIntent.putExtra("SCROLL_SPEED", seekSpeed.getProgress() + 1);
        serviceIntent.putExtra("FONT_SIZE", seekFontSize.getProgress() + 14);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        // تصغير التطبيق تلقائياً لتتمكن من فتح الكاميرا فوراً
        moveTaskToBack(true);
    }
}
