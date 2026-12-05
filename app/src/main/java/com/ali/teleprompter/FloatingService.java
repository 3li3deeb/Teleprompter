package com.ali.teleprompter;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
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
    private final Handler scrollHandler = new Handler(Looper.getMainLooper());
    private boolean isScrolling = true;
    private int scrollSpeed = 4;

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
            scrollSpeed = intent.getIntExtra("SCROLL_SPEED", 4);
            int fontSize = intent.getIntExtra("FONT_SIZE", 22);
            int opacityPercent = intent.getIntExtra("OPACITY_PERCENT", 70);

            if (floatingView == null) {
                setupOverlay(text, fontSize, opacityPercent);
            } else {
                TextView tv = floatingView.findViewById(R.id.tvOverlayText);
                View root = floatingView.findViewById(R.id.overlayRoot);
                tv.setText(text);
                tv.setTextSize(fontSize);
                applyOpacity(root, opacityPercent);
                scrollView.scrollTo(0, 0);
            }
        }
        return START_NOT_STICKY;
    }

    private void applyOpacity(View root, int opacityPercent) {
        int alpha = (int) ((opacityPercent / 100.0f) * 255);
        root.setBackgroundColor(Color.argb(alpha, 0, 0, 0));
    }

    private int dpToPx(int dp) {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        return Math.round(dp * metrics.density);
    }

    private void setupOverlay(String text, int fontSize, int opacityPercent) {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        floatingView = LayoutInflater.from(this).inflate(R.layout.overlay_layout, null);

        int layoutFlag = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        int initialWidth = dpToPx(320);
        int initialHeight = dpToPx(220);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                initialWidth,
                initialHeight,
                layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dpToPx(20);
        params.y = dpToPx(50);

        View overlayRoot = floatingView.findViewById(R.id.overlayRoot);
        TextView tvOverlayText = floatingView.findViewById(R.id.tvOverlayText);
        scrollView = floatingView.findViewById(R.id.scrollView);
        Button btnPlayPause = floatingView.findViewById(R.id.btnPlayPause);
        Button btnRestart = floatingView.findViewById(R.id.btnRestart);
        Button btnClose = floatingView.findViewById(R.id.btnClose);
        View dragBar = floatingView.findViewById(R.id.dragBar);
        View resizeHandle = floatingView.findViewById(R.id.resizeHandle);

        tvOverlayText.setText(text);
        tvOverlayText.setTextSize(fontSize);
        applyOpacity(overlayRoot, opacityPercent);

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

        // سحب النافذة وتحريك مكانها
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

        // تغيير حجم النافذة طولياً وعرضياً من مقبض الزاوية
        resizeHandle.setOnTouchListener(new View.OnTouchListener() {
            private int startWidth, startHeight;
            private float startTouchX, startTouchY;
            private final int minWidth = dpToPx(200);
            private final int minHeight = dpToPx(130);

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startWidth = params.width;
                        startHeight = params.height;
                        startTouchX = event.getRawX();
                        startTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int newWidth = startWidth + (int) (event.getRawX() - startTouchX);
                        int newHeight = startHeight + (int) (event.getRawY() - startTouchY);
                        params.width = Math.max(minWidth, newWidth);
                        params.height = Math.max(minHeight, newHeight);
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
