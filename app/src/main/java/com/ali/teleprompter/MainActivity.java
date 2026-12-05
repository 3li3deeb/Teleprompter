package com.ali.teleprompter;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText etScript;
    private SeekBar seekSpeed, seekFontSize, seekOpacity;
    private TextView tvSpeedLabel, tvFontLabel, tvOpacityLabel, tvPreviewText;
    private ScrollView previewScrollView;

    private final Handler previewHandler = new Handler(Looper.getMainLooper());
    private int currentSpeed = 4;
    private int currentFontSize = 22;
    private int currentOpacity = 70;

    private final Runnable previewRunnable = new Runnable() {
        @Override
        public void run() {
            if (previewScrollView != null) {
                if (!previewScrollView.canScrollVertically(1)) {
                    previewScrollView.scrollTo(0, 0);
                } else {
                    previewScrollView.smoothScrollBy(0, currentSpeed);
                }
            }
            previewHandler.postDelayed(this, 30);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etScript = findViewById(R.id.etScript);
        seekSpeed = findViewById(R.id.seekSpeed);
        seekFontSize = findViewById(R.id.seekFontSize);
        seekOpacity = findViewById(R.id.seekOpacity);

        tvSpeedLabel = findViewById(R.id.tvSpeedLabel);
        tvFontLabel = findViewById(R.id.tvFontLabel);
        tvOpacityLabel = findViewById(R.id.tvOpacityLabel);
        tvPreviewText = findViewById(R.id.tvPreviewText);
        previewScrollView = findViewById(R.id.previewScrollView);
        Button btnStart = findViewById(R.id.btnStart);

        updatePreviewAppearance();

        etScript.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String txt = s.toString().trim();
                tvPreviewText.setText(txt.isEmpty()
                        ? "هذا نص تجريبي لمعاينة سرعة التمرير وحجم الخط ودرجة الشفافية قبل بدء التصوير..."
                        : txt);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        seekSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                currentSpeed = progress + 1;
                tvSpeedLabel.setText("السرعة: " + currentSpeed);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekFontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                currentFontSize = progress + 14;
                tvFontLabel.setText("حجم الخط: " + currentFontSize);
                tvPreviewText.setTextSize(currentFontSize);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekOpacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                currentOpacity = progress;
                tvOpacityLabel.setText("الشفافية: " + currentOpacity + "%");
                updatePreviewAppearance();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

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

    private void updatePreviewAppearance() {
        int alpha = (int) ((currentOpacity / 100.0f) * 255);
        previewScrollView.setBackgroundColor(Color.argb(alpha, 0, 0, 0));
    }

    private void startFloatingTeleprompter(String text) {
        Intent serviceIntent = new Intent(this, FloatingService.class);
        serviceIntent.putExtra("SCRIPT_TEXT", text);
        serviceIntent.putExtra("SCROLL_SPEED", currentSpeed);
        serviceIntent.putExtra("FONT_SIZE", currentFontSize);
        serviceIntent.putExtra("OPACITY_PERCENT", currentOpacity);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        moveTaskToBack(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        previewHandler.post(previewRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        previewHandler.removeCallbacks(previewRunnable);
    }
}
