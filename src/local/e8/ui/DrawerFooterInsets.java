package local.e8.ui;

import android.content.res.Configuration;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import java.util.WeakHashMap;

/** Keep the account footer above the car's reserved bottom display area. */
public final class DrawerFooterInsets implements ViewTreeObserver.OnGlobalLayoutListener,
        View.OnAttachStateChangeListener, Runnable {
    private static final WeakHashMap<View, Boolean> installed = new WeakHashMap<>();
    private final View footer;
    private String lastDiagnostic;
    private final int originalBottomMargin;
    private final Rect visible = new Rect();
    private final int[] location = new int[2];

    private DrawerFooterInsets(View footer) {
        this.footer = footer;
        originalBottomMargin = ((ViewGroup.MarginLayoutParams) footer.getLayoutParams()).bottomMargin;
    }

    public static void install(View footer) {
        android.util.Log.i("E8Footer", "install footer=" + footer + " mode=" + (footer == null ? -1 : footer.getResources().getConfiguration().uiMode));
        if (footer == null || (footer.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_TYPE_MASK) != Configuration.UI_MODE_TYPE_CAR
                || !(footer.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)
                || installed.containsKey(footer)) return;
        installed.put(footer, Boolean.TRUE);
        DrawerFooterInsets listener = new DrawerFooterInsets(footer);
        footer.addOnAttachStateChangeListener(listener);
        if (footer.isAttachedToWindow()) listener.onViewAttachedToWindow(footer);
    }

    @Override public void onViewAttachedToWindow(View view) {
        view.getViewTreeObserver().addOnGlobalLayoutListener(this);
        view.post(this);
    }

    @Override public void onViewDetachedFromWindow(View view) {
        if (view.getViewTreeObserver().isAlive())
            view.getViewTreeObserver().removeOnGlobalLayoutListener(this);
        view.removeCallbacks(this);
    }

    @Override public void run() { onGlobalLayout(); }

    @Override public void onGlobalLayout() {
        if (!(footer.getParent() instanceof View)) return;
        View parent = (View) footer.getParent();
        if (parent.getHeight() <= 0) return;
        parent.getWindowVisibleDisplayFrame(visible);
        if (visible.isEmpty()) return;
        parent.getLocationOnScreen(location);
        android.view.WindowInsets rootInsets = parent.getRootWindowInsets();
        android.view.WindowManager wm = parent.getContext().getSystemService(android.view.WindowManager.class);
        android.view.WindowMetrics metrics = wm.getCurrentWindowMetrics();
        int bars = metrics.getWindowInsets().getInsetsIgnoringVisibility(
                android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout()).bottom;
        int safeBottom = Math.min(visible.bottom, metrics.getBounds().bottom - bars);
        // This car firmware reports zero bar insets even though appBounds excludes its dock.
        // Use the same application bounds Android uses to clip accessible controls.
        Rect appBounds = null;
        try {
            Object wc = Configuration.class.getField("windowConfiguration")
                    .get(parent.getResources().getConfiguration());
            appBounds = (Rect) wc.getClass().getMethod("getAppBounds").invoke(wc);
            if (appBounds != null && !appBounds.isEmpty()) safeBottom = Math.min(safeBottom, appBounds.bottom);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            android.graphics.Point appSize = new android.graphics.Point();
            if (parent.getDisplay() != null) {
                parent.getDisplay().getSize(appSize);
                if (appSize.y > 0) safeBottom = Math.min(safeBottom, metrics.getBounds().top + appSize.y);
            }
        }
        int inset = Math.max(0, location[1] + parent.getHeight() - safeBottom);
        String diagnostic = "parentHeight=" + parent.getHeight() + " visible=" + visible
                + " appBounds=" + appBounds + " bars=" + bars + " inset=" + inset;
        if (!diagnostic.equals(lastDiagnostic)) { android.util.Log.i("E8Footer", diagnostic); lastDiagnostic = diagnostic; }
        // Do not treat the keyboard or an invalid frame as a bottom system inset.
        if (inset > parent.getHeight() / 3) return;
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) footer.getLayoutParams();
        int desired = originalBottomMargin + inset;
        if (lp.bottomMargin != desired) {
            lp.bottomMargin = desired;
            footer.setLayoutParams(lp);
        }
    }
}
