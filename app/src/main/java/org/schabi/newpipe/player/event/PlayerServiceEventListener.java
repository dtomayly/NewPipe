package org.schabi.newpipe.player.event;

import com.google.android.exoplayer2.PlaybackException;

public interface PlayerServiceEventListener extends PlayerEventListener {
    void onViewCreated();

    /**
     * @return whether the user can see the video details, i.e. {@code false} if the screen is off
     * or if another app is open
     */
    boolean isFragmentVisible();

    void onFullscreenStateChanged(boolean fullscreen);

    void onScreenRotationButtonClicked();

    void onMoreOptionsLongClicked();

    void onPlayerError(PlaybackException error, boolean isCatchableException);

    void hideSystemUiIfNeeded();
}
