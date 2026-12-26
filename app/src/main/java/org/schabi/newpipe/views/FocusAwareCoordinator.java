/*
 * Copyright (C) Eltex ltd 2019 <eltex@eltex-co.ru>
 * FocusAwareCoordinator.java is part of NewPipe.
 *
 * NewPipe is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * NewPipe is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with NewPipe.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.schabi.newpipe.views;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import org.schabi.newpipe.R;
import org.schabi.newpipe.util.DeviceUtils;

import java.lang.ref.WeakReference;

public final class FocusAwareCoordinator extends CoordinatorLayout {
    private final Rect childFocus = new Rect();
    /** The element of the main fragment which was selected most recently. */
    private WeakReference<View> lastMainFragmentFocus = new WeakReference<>(null);
    /** The list which contains that element, if any, and its position there. */
    private WeakReference<RecyclerView> lastFocusedList = new WeakReference<>(null);
    private int lastFocusedPosition = RecyclerView.NO_POSITION;

    public FocusAwareCoordinator(@NonNull final Context context) {
        super(context);
    }

    public FocusAwareCoordinator(@NonNull final Context context,
                                 @Nullable final AttributeSet attrs) {
        super(context, attrs);
    }

    public FocusAwareCoordinator(@NonNull final Context context,
                                 @Nullable final AttributeSet attrs, final int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    public void requestChildFocus(final View child, final View focused) {
        super.requestChildFocus(child, focused);

        if (!isInTouchMode()) {
            if (focused.getHeight() >= getHeight()) {
                focused.getFocusedRect(childFocus);

                ((ViewGroup) child).offsetDescendantRectToMyCoords(focused, childFocus);
            } else {
                focused.getHitRect(childFocus);

                ((ViewGroup) child).offsetDescendantRectToMyCoords((View) focused.getParent(),
                        childFocus);
            }

            requestChildRectangleOnScreen(child, childFocus, false);
        }
    }

    @Override
    public boolean dispatchKeyEvent(final KeyEvent event) {
        // The focus may move as soon as the selected element opens something (e.g. because its list
        // is updated), so remember it before that happens.
        final View child = getFocusedChild();
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0
                && DeviceUtils.isConfirmKey(event.getKeyCode())
                && child != null && child.getId() == R.id.fragment_holder) {
            saveMainFragmentFocus(child.findFocus());
        }
        return super.dispatchKeyEvent(event);
    }

    private void saveMainFragmentFocus(@NonNull final View focused) {
        lastMainFragmentFocus = new WeakReference<>(focused);
        lastFocusedList = new WeakReference<>(null);
        lastFocusedPosition = RecyclerView.NO_POSITION;

        View item = focused;
        while (item.getParent() instanceof View parent && parent != this) {
            if (parent instanceof RecyclerView list) {
                lastFocusedList = new WeakReference<>(list);
                lastFocusedPosition = list.getChildAdapterPosition(item);
                return;
            }
            item = parent;
        }
    }

    /**
     * Moves the focus back to the element of the main fragment which was selected most recently
     * (e.g. to the video which was opened). The views of a list may have been replaced in the
     * meantime, so in that case the element at the same position is used.
     */
    public void restoreMainFragmentFocus() {
        final RecyclerView list = lastFocusedList.get();
        if (list != null && list.isShown()) {
            final RecyclerView.ViewHolder holder =
                    list.findViewHolderForAdapterPosition(lastFocusedPosition);
            if (holder != null && holder.itemView.requestFocus()) {
                return;
            }
        }

        final View lastFocus = lastMainFragmentFocus.get();
        if (lastFocus != null && lastFocus.isShown()) {
            lastFocus.requestFocus();
        }
    }

    /**
     * Applies window insets to all children, not just for the first who consume the insets.
     * Makes possible for multiple fragments to co-exist. Without this code
     * the first ViewGroup who consumes will be the last who receive the insets
     */
    @Override
    public WindowInsets dispatchApplyWindowInsets(final WindowInsets insets) {
        boolean consumed = false;
        for (int i = 0; i < getChildCount(); i++) {
            final View child = getChildAt(i);
            final WindowInsets res = child.dispatchApplyWindowInsets(insets);
            if (res.isConsumed()) {
                consumed = true;
            }
        }

        return consumed ? WindowInsetsCompat.CONSUMED.toWindowInsets() : insets;
    }

    /**
     * Adjusts player's controls manually because onApplyWindowInsets doesn't work when multiple
     * receivers adjust its bounds. So when two listeners are present (like in profile page)
     * the player's controls will not receive insets. This method fixes it
     */
    @Override
    public WindowInsets onApplyWindowInsets(final WindowInsets windowInsets) {
        final var windowInsetsCompat = WindowInsetsCompat.toWindowInsetsCompat(windowInsets, this);
        final var insets = windowInsetsCompat.getInsets(WindowInsetsCompat.Type.systemBars());
        final ViewGroup controls = findViewById(R.id.playbackControlRoot);
        if (controls != null) {
            controls.setPadding(insets.left, insets.top, insets.right, insets.bottom);
        }
        return super.onApplyWindowInsets(windowInsets);
    }
}
