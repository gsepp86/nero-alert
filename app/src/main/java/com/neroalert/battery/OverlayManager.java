package com.neroalert.battery;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

public class OverlayManager {

    private final Context context;
    private final WindowManager windowManager;

    private View view;
    private TextView percentView;
    private TextView messageView;
    private int threshold = 15;

    public OverlayManager(Context context) {
        this.context = context;
        this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    public boolean canDraw() {
        if (Build.VERSION.SDK_INT >= 23) {
            return Settings.canDrawOverlays(context);
        }
        return true;
    }

    public boolean isShowing() {
        return view != null;
    }

    public boolean show(int percent, int threshold) {
        this.threshold = threshold;

        if (view != null) {
            updatePercent(percent);
            return true;
        }
        if (!canDraw() || windowManager == null) {
            return false;
        }

        LayoutInflater inflater = LayoutInflater.from(context);
        view = inflater.inflate(R.layout.overlay_alert, null);
        percentView = (TextView) view.findViewById(R.id.overlay_percent);
        messageView = (TextView) view.findViewById(R.id.overlay_message);

        Button dismiss = (Button) view.findViewById(R.id.overlay_dismiss);
        dismiss.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hide();
            }
        });

        updatePercent(percent);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_FULLSCREEN
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.OPAQUE);

        try {
            windowManager.addView(view, params);
            return true;
        } catch (Exception e) {
            view = null;
            percentView = null;
            messageView = null;
            return false;
        }
    }

    public void updatePercent(int percent) {
        if (percentView != null) {
            percentView.setText(context.getString(R.string.overlay_percent, percent));
        }
        if (messageView != null) {
            messageView.setText(context.getString(R.string.overlay_message, threshold));
        }
    }

    public void hide() {
        if (view == null) {
            return;
        }
        try {
            if (windowManager != null) {
                windowManager.removeView(view);
            }
        } catch (Exception ignored) {
            // View was already detached.
        }
        view = null;
        percentView = null;
        messageView = null;
    }

    private int overlayType() {
        if (Build.VERSION.SDK_INT >= 26) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_PHONE;
    }
}
