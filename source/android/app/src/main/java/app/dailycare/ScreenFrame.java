package app.dailycare;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;

/** Resize the content viewport itself, including fixed-position WebView controls. */
final class ScreenFrame {
    private ScreenFrame() {}

    static FrameLayout attach(Activity activity, View content, int background) {
        FrameLayout frame = new FrameLayout(activity);
        frame.setBackgroundColor(background);
        frame.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        // Older windows are already fitted by the system with adjustResize.
        if (Build.VERSION.SDK_INT >= 30) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            frame.setOnApplyWindowInsetsListener((view, window) -> {
                Insets safe = window.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        activity.setContentView(frame);
        frame.requestApplyInsets();
        return frame;
    }
}
