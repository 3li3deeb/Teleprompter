package com.ali.teleprompter;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.app.NotificationCompat;

public class FloatingService extends Service {

    private WindowManager windowManager;
    private View floatingView;
    private ScrollView scrollView;
    private Handler scrollHandler = new Handler(Looper.getMainLooper());
    private boolean isScrolling = true;
    private int scrollSpeed = 3;

    private final Runnable scrollRunnable = new Runnable() {
        @Override
        public void run() {
            if (isScrolling && scrollView != null) {
                scrollView.smoothScrollBy(0, scrollSpeed);
            }
            scrollHandler.postDelayed(this, 30);
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundNotification();
    }

    private void startForegroundNotification() {
        String channelId = "teleprompter_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId, "المُلقّن العائم", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(this, channelId)
                .setContentTitle("المُلقّن الآلي يعمل")
                .setContentText("افتح الكاميرا وابدأ التسجيل")
                .setSmallIcon(android.R.drawable.ic_menu_edit)
                .build();

        startForeground(1, notification);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String text = intent.getStringExtra("SCRIPT_TEXT");
            scrollSpeed = intent.getIntExtra("SCROLL_SPEED", 3);
            int fontSize = intent.getIntExtra("FONT_SIZE", 22);

            if (floatingView == null) {
                setupOverlay(text, fontSize);
            } else {
                TextView tv = floatingView.findViewById(R.id.tvOverlayText);
                tv.setText(text);
                tv.setTextSize(fontSize);
                scrollView.scrollTo(0, 0);
            }
        }
        return START_NOT_STICKY;
    }

    private void setupOverlay(String text, int fontSize) {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        floatingView = LayoutInflater.from(this).inflate(R.layout.overlay_layout, null);

        int layoutFlag = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = 60;

        TextView tvOverlayText = floatingView.findViewById(R.id.tvOverlayText);
        scrollView = floatingView.findViewById(R.id.scrollView);
        Button btnPlayPause = floatingView.findViewById(R.id.btnPlayPause);
        Button btnRestart = floatingView.findViewById(R.id.btnRestart);
        Button btnClose = floatingView.findViewById(R.id.btnClose);
        View dragBar = floatingView.findViewById(R.id.dragBar);

        tvOverlayText.setText(text);
        tvOverlayText.setTextSize(fontSize);

        btnPlayPause.setOnClickListener(v -> {
            isScrolling = !isScrolling;
            btnPlayPause.setText(isScrolling ? "إيقاف" : "تشغيل");
        });

        btnRestart.setOnClickListener(v -> {
            scrollView.scrollTo(0, 0);
            isScrolling = true;
            btnPlayPause.setText("إيقاف");
        });

        btnClose.setOnClickListener(v -> stopSelf());

        // إمكانية سحب النافذة ووضعها قرب عدسة الكاميرا
        dragBar.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(floatingView, params);
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(floatingView, params);
        scrollHandler.post(scrollRunnable);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        scrollHandler.removeCallbacks(scrollRunnable);
        if (floatingView != null && windowManager != null) {
            windowManager.removeView(floatingView);
        }
    }
}
