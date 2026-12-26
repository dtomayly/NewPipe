package org.schabi.newpipe.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.ViewPager;

import org.schabi.newpipe.util.DeviceUtils;

/**
 * A {@link ViewPager} which doesn't change the page with the arrow keys of the remote control of a
 * TV, so that the focus can move from the page to the views next to it.
 */
public final class FocusAwareViewPager extends ViewPager {
    public FocusAwareViewPager(@NonNull final Context context) {
        super(context);
    }

    public FocusAwareViewPager(@NonNull final Context context,
                               @Nullable final AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public boolean executeKeyEvent(@NonNull final KeyEvent event) {
        return !DeviceUtils.isTv(getContext()) && super.executeKeyEvent(event);
    }
}
