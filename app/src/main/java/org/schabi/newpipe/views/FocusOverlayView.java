/*
 * Copyright 2019 Alexander Rvachev <rvacheva@nxt.ru>
 * FocusOverlayView.java is part of NewPipe
 *
 * License: GPL-3.0+
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package org.schabi.newpipe.views;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import org.schabi.newpipe.R;
import org.schabi.newpipe.util.ThemeHelper;

import java.lang.ref.WeakReference;

public final class FocusOverlayView extends Drawable implements
        ViewTreeObserver.OnGlobalFocusChangeListener,
        ViewTreeObserver.OnDrawListener,
        ViewTreeObserver.OnGlobalLayoutListener,
        ViewTreeObserver.OnScrollChangedListener, ViewTreeObserver.OnTouchModeChangeListener {

    /** How much the focused card of a grid grows. */
    private static final float CARD_SCALE = 1.04f;
    private static final long CARD_SCALE_DURATION_MILLIS = 150;

    private boolean isInTouchMode;

    private final Rect focusRect = new Rect();
    private final RectF frame = new RectF();

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int fillColor;
    private final int playerFillColor;
    private final float cornerRadius;
    /** Everything which is lower than this gets completely round ends. */
    private final float maxPillHeight;
    private final float cardElevation;
    private final float seekBarThumbRadius;
    private WeakReference<View> focusedCard = new WeakReference<>(null);

    private final Handler animator = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(final Message msg) {
            updateRect();
        }
    };

    private WeakReference<View> focused;

    public FocusOverlayView(final Context context) {
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(
                context.getResources().getDimension(R.dimen.tv_focus_stroke_width));
        // white can't be seen on the background of the light theme
        linePaint.setColor(ThemeHelper.isLightThemeSelected(context)
                ? ThemeHelper.resolveColorFromAttr(context, R.attr.brand_color)
                : ContextCompat.getColor(context, R.color.white));
        fillColor = ContextCompat.getColor(context, R.color.tv_focus_highlight_color);
        playerFillColor = ContextCompat.getColor(context, R.color.tv_focus_highlight_player);
        cornerRadius = context.getResources().getDimension(R.dimen.tv_focus_corner_radius);
        maxPillHeight = context.getResources().getDimension(R.dimen.tv_focus_max_pill_height);
        cardElevation = context.getResources().getDimension(R.dimen.tv_focus_card_elevation);
        seekBarThumbRadius = context.getResources()
                .getDimension(R.dimen.tv_focus_seek_bar_thumb_radius);
    }

    @Override
    public void onGlobalFocusChanged(final View oldFocus, final View newFocus) {
        if (newFocus != null) {
            focused = new WeakReference<>(newFocus);
        } else {
            focused = null;
        }

        updateFocusedCard(newFocus);
        updateRect();

        animator.sendEmptyMessageDelayed(0, 1000);
    }

    /**
     * Lets the focused card of a grid grow a bit, and the one which was focused before shrink.
     *
     * @param newFocus the view which is focused now, if any
     */
    private void updateFocusedCard(@Nullable final View newFocus) {
        final View oldCard = focusedCard.get();
        final View newCard = !isInTouchMode && isCard(newFocus) ? newFocus : null;
        if (oldCard == newCard) {
            return;
        }

        if (oldCard != null) {
            oldCard.animate().scaleX(1).scaleY(1).translationZ(0)
                    .setDuration(CARD_SCALE_DURATION_MILLIS);
        }
        if (newCard != null) {
            // the list cuts off everything outside of it, so grow away from its edges
            final View list = (View) newCard.getParent();
            final float growthX = newCard.getWidth() * (CARD_SCALE - 1) / 2;
            newCard.setPivotX(newCard.getLeft() < growthX ? 0
                    : list.getWidth() - newCard.getRight() < growthX ? newCard.getWidth()
                    : newCard.getWidth() / 2f);
            final float growthY = newCard.getHeight() * (CARD_SCALE - 1) / 2;
            newCard.setPivotY(newCard.getTop() < growthY ? 0
                    : list.getHeight() - newCard.getBottom() < growthY ? newCard.getHeight()
                    : newCard.getHeight() / 2f);
            newCard.animate().scaleX(CARD_SCALE).scaleY(CARD_SCALE).translationZ(cardElevation)
                    .setDuration(CARD_SCALE_DURATION_MILLIS);
        }
        focusedCard = new WeakReference<>(newCard);
    }

    private static boolean isCard(@Nullable final View view) {
        return view != null && view.getWidth() != 0
                && view.getParent() instanceof RecyclerView list
                && view.getWidth() < list.getWidth() * 0.6f;
    }

    /**
     * @param view the focused view
     * @return whether the background of the view already shows that it is focused, see
     * {@code tv_item_background.xml}, or the rows of the settings
     */
    private static boolean hasOwnHighlight(@NonNull final View view) {
        return view.getBackground() instanceof StateListDrawable
                || view.getBackground() instanceof RippleDrawable
                && view.getParent() instanceof RecyclerView;
    }

    private static boolean isInsidePlayer(@NonNull final View view) {
        View current = view;
        while (current.getParent() instanceof View parent) {
            if (parent.getId() == R.id.playbackControlRoot
                    || parent.getId() == R.id.itemsListPanel) {
                return true;
            }
            current = parent;
        }
        return false;
    }

    private void updateRect() {
        final View focusedView = focused == null ? null : this.focused.get();

        final int l = focusRect.left;
        final int r = focusRect.right;
        final int t = focusRect.top;
        final int b = focusRect.bottom;

        if (focusedView != null && isShown(focusedView)) {
            focusedView.getGlobalVisibleRect(focusRect);
        }

        if (shouldClearFocusRect(focusedView, focusRect)) {
            focusRect.setEmpty();
        }

        if (l != focusRect.left || r != focusRect.right
                || t != focusRect.top || b != focusRect.bottom) {
            invalidateSelf();
        }
    }

    private boolean isShown(@NonNull final View view) {
        return view.getWidth() != 0 && view.getHeight() != 0 && view.isShown();
    }

    @Override
    public void onDraw() {
        updateRect();
    }

    @Override
    public void onScrollChanged() {
        updateRect();

        animator.removeMessages(0);
        animator.sendEmptyMessageDelayed(0, 1000);
    }

    @Override
    public void onGlobalLayout() {
        updateRect();

        animator.sendEmptyMessageDelayed(0, 1000);
    }

    @Override
    public void onTouchModeChanged(final boolean inTouchMode) {
        this.isInTouchMode = inTouchMode;

        updateFocusedCard(focused == null ? null : focused.get());
        if (inTouchMode) {
            updateRect();
        } else {
            invalidateSelf();
        }
    }

    public void setCurrentFocus(final View newFocus) {
        if (newFocus == null) {
            return;
        }

        this.isInTouchMode = newFocus.isInTouchMode();

        onGlobalFocusChanged(null, newFocus);
    }

    @Override
    public void draw(@NonNull final Canvas canvas) {
        final View focusedView = focused == null ? null : focused.get();
        if (isInTouchMode || focusRect.width() == 0 || focusedView == null
                || hasOwnHighlight(focusedView)) {
            return;
        }

        frame.set(focusRect);
        if (focusedView.getId() == R.id.detail_thumbnail_root_layout) {
            // don't cover the video, a thin line around it is enough
            final float inset = linePaint.getStrokeWidth() / 2;
            frame.inset(inset, inset);
            canvas.drawRoundRect(frame, cornerRadius, cornerRadius, linePaint);
        } else if (focusRect.height() < getBounds().height() / 2) {
            // everything bigger is a page or a list without any elements
            fillPaint.setColor(isInsidePlayer(focusedView) ? playerFillColor : fillColor);
            if (focusedView instanceof SeekBar seekBar && seekBar.getThumb() != null) {
                final float thumbX = seekBar.getThumb().getBounds().exactCenterX()
                        + seekBar.getPaddingLeft() - seekBar.getThumbOffset();
                canvas.drawCircle(frame.left + thumbX, frame.centerY(), seekBarThumbRadius,
                        fillPaint);
            } else if (focusedView.getBackground() instanceof RippleDrawable ripple
                    && ripple.getNumberOfLayers() == 0) {
                // Android already draws a fainter circle for these buttons, so use its size
                canvas.drawCircle(frame.centerX(), frame.centerY(), ripple.getRadius() > 0
                        ? ripple.getRadius()
                        : (float) Math.hypot(frame.width(), frame.height()) / 2, fillPaint);
            } else {
                final float radius = frame.height() <= maxPillHeight
                        ? Math.min(frame.width(), frame.height()) / 2 : cornerRadius;
                canvas.drawRoundRect(frame, radius, radius, fillPaint);
            }
        }
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSPARENT;
    }

    @Override
    public void setAlpha(final int alpha) {
    }

    @Override
    public void setColorFilter(final ColorFilter colorFilter) {
    }

    /*
     * When any view in the player looses it's focus (after setVisibility(GONE)) the focus gets
     * added to the whole fragment which has a width and height equal to the window frame.
     * The easiest way to avoid the unneeded frame is to skip highlighting of rect that is
     * equal to the overlayView bounds
     * */
    private boolean shouldClearFocusRect(@Nullable final View focusedView, final Rect focusedRect) {
        return focusedView == null || focusedRect.equals(getBounds());
    }

    public static void setupFocusObserver(final Dialog dialog) {
        final Rect displayRect = new Rect();

        final Window window = dialog.getWindow();
        assert window != null;

        final View decor = window.getDecorView();
        decor.getWindowVisibleDisplayFrame(displayRect);

        final FocusOverlayView overlay = new FocusOverlayView(dialog.getContext());
        overlay.setBounds(0, 0, displayRect.width(), displayRect.height());

        setupOverlay(window, overlay);
    }

    public static void setupFocusObserver(final Activity activity) {
        final Rect displayRect = new Rect();

        final Window window = activity.getWindow();
        final View decor = window.getDecorView();
        decor.getWindowVisibleDisplayFrame(displayRect);

        final FocusOverlayView overlay = new FocusOverlayView(activity);
        overlay.setBounds(0, 0, displayRect.width(), displayRect.height());

        setupOverlay(window, overlay);
    }

    private static void setupOverlay(final Window window, final FocusOverlayView overlay) {
        final ViewGroup decor = (ViewGroup) window.getDecorView();
        decor.getOverlay().add(overlay);

        fixFocusHierarchy(decor);

        final ViewTreeObserver observer = decor.getViewTreeObserver();
        observer.addOnScrollChangedListener(overlay);
        observer.addOnGlobalFocusChangeListener(overlay);
        observer.addOnGlobalLayoutListener(overlay);
        observer.addOnTouchModeChangeListener(overlay);
        observer.addOnDrawListener(overlay);

        overlay.setCurrentFocus(decor.getFocusedChild());

        // Some key presses don't actually move focus, but still result in movement on screen.
        // For example, MovementMethod of TextView may cause requestRectangleOnScreen() due to
        // some "focusable" spans, which in turn causes CoordinatorLayout to "scroll" it's children.
        // Unfortunately many such forms of "scrolling" do not count as scrolling for purpose
        // of dispatching ViewTreeObserver callbacks, so we have to intercept them by directly
        // receiving keys from Window.
        window.setCallback(new SimpleWindowCallback(window.getCallback()) {
            @Override
            public boolean dispatchKeyEvent(final KeyEvent event) {
                final boolean res = super.dispatchKeyEvent(event);
                overlay.onKey(event);
                return res;
            }
        });
    }

    private void onKey(final KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return;
        }

        updateRect();

        animator.sendEmptyMessageDelayed(0, 100);
    }

    private static void fixFocusHierarchy(final View decor) {
        // During Android 8 development some dumb ass decided, that action bar has to be
        // a keyboard focus cluster. Unfortunately, keyboard clusters do not work for primary
        // auditory of key navigation — Android TV users (Android TV remotes do not have
        // keyboard META key for moving between clusters). We have to fix this unfortunate accident
        // While we are at it, let's deal with touchscreenBlocksFocus too.

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        if (!(decor instanceof ViewGroup)) {
            return;
        }

        clearFocusObstacles((ViewGroup) decor);
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private static void clearFocusObstacles(final ViewGroup viewGroup) {
        viewGroup.setTouchscreenBlocksFocus(false);

        if (viewGroup.isKeyboardNavigationCluster()) {
            viewGroup.setKeyboardNavigationCluster(false);

            return; // clusters aren't supposed to nest
        }

        final int childCount = viewGroup.getChildCount();

        for (int i = 0; i < childCount; ++i) {
            final View view = viewGroup.getChildAt(i);

            if (view instanceof ViewGroup) {
                clearFocusObstacles((ViewGroup) view);
            }
        }
    }
}
