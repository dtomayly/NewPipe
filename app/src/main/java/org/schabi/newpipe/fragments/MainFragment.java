package org.schabi.newpipe.fragments;

import static android.widget.RelativeLayout.ABOVE;
import static android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM;
import static android.widget.RelativeLayout.ALIGN_PARENT_TOP;
import static android.widget.RelativeLayout.BELOW;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RelativeLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapterMenuWorkaround;
import androidx.preference.PreferenceManager;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;

import org.schabi.newpipe.BaseFragment;
import org.schabi.newpipe.R;
import org.schabi.newpipe.databinding.FragmentMainBinding;
import org.schabi.newpipe.databinding.TvNavigationItemBinding;
import org.schabi.newpipe.error.ErrorInfo;
import org.schabi.newpipe.error.ErrorUtil;
import org.schabi.newpipe.error.UserAction;
import org.schabi.newpipe.local.playlist.LocalPlaylistFragment;
import org.schabi.newpipe.settings.tabs.Tab;
import org.schabi.newpipe.settings.tabs.TabsManager;
import org.schabi.newpipe.util.DeviceUtils;
import org.schabi.newpipe.util.NavigationHelper;
import org.schabi.newpipe.util.ServiceHelper;
import org.schabi.newpipe.views.ScrollableTabLayout;

import java.util.ArrayList;
import java.util.List;

public class MainFragment extends BaseFragment
        implements TabLayout.OnTabSelectedListener, BackPressable {
    private FragmentMainBinding binding;
    private SelectedTabsPagerAdapter pagerAdapter;

    private final List<Tab> tabsList = new ArrayList<>();
    private TabsManager tabsManager;

    private boolean hasTabsChanged = false;

    private SharedPreferences prefs;
    private boolean youtubeRestrictedModeEnabled;
    private String youtubeRestrictedModeEnabledKey;
    private boolean mainTabsPositionBottom;
    private String mainTabsPositionKey;
    private Drawable defaultTabIndicator;
    /** Whether to show the tabs in a navigation rail at the side of the screen. */
    private boolean useNavigationRail;

    /*//////////////////////////////////////////////////////////////////////////
    // Fragment's LifeCycle
    //////////////////////////////////////////////////////////////////////////*/

    @Override
    public void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
        tabsManager = TabsManager.getManager(activity);
        tabsManager.setSavedTabsListener(() -> {
            if (DEBUG) {
                Log.d(TAG, "TabsManager.SavedTabsChangeListener: "
                        + "onTabsChanged called, isResumed = " + isResumed());
            }
            if (isResumed()) {
                setupTabs();
            } else {
                hasTabsChanged = true;
            }
        });

        prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        youtubeRestrictedModeEnabledKey = getString(R.string.youtube_restricted_mode_enabled);
        youtubeRestrictedModeEnabled = prefs.getBoolean(youtubeRestrictedModeEnabledKey, false);
        mainTabsPositionKey = getString(R.string.main_tabs_position_key);
        mainTabsPositionBottom = prefs.getBoolean(mainTabsPositionKey, true);
        useNavigationRail = DeviceUtils.isTv(requireContext());
    }

    @Override
    public View onCreateView(@NonNull final LayoutInflater inflater,
                             @Nullable final ViewGroup container,
                             @Nullable final Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_main, container, false);
    }

    @Override
    protected void initViews(final View rootView, final Bundle savedInstanceState) {
        super.initViews(rootView, savedInstanceState);

        binding = FragmentMainBinding.bind(rootView);

        if (useNavigationRail) {
            initNavigationRail();
            setupTabs();
            // wait until the current tab has been restored
            rootView.post(() -> {
                if (binding != null && !binding.pager.hasFocus()) {
                    focusNavigationRail();
                }
            });
            return;
        }

        defaultTabIndicator = binding.mainTabLayout.getTabSelectedIndicator();
        binding.mainTabLayout.setupWithViewPager(binding.pager);
        binding.mainTabLayout.addOnTabSelectedListener(this);

        setupTabs();
        updateTabLayoutPosition();
    }

    @Override
    public void onResume() {
        super.onResume();

        final boolean newYoutubeRestrictedModeEnabled =
                prefs.getBoolean(youtubeRestrictedModeEnabledKey, false);
        if (youtubeRestrictedModeEnabled != newYoutubeRestrictedModeEnabled || hasTabsChanged) {
            youtubeRestrictedModeEnabled = newYoutubeRestrictedModeEnabled;
            setupTabs();
        }

        final boolean newMainTabsPosition = prefs.getBoolean(mainTabsPositionKey, true);
        if (mainTabsPositionBottom != newMainTabsPosition) {
            mainTabsPositionBottom = newMainTabsPosition;
            if (!useNavigationRail) {
                updateTabLayoutPosition();
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        tabsManager.unsetSavedTabsListener();
        if (binding != null) {
            binding.pager.setAdapter(null);
            binding = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /*//////////////////////////////////////////////////////////////////////////
    // Menu
    //////////////////////////////////////////////////////////////////////////*/

    @Override
    public void onCreateOptionsMenu(@NonNull final Menu menu,
                                    @NonNull final MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        if (DEBUG) {
            Log.d(TAG, "onCreateOptionsMenu() called with: "
                    + "menu = [" + menu + "], inflater = [" + inflater + "]");
        }
        inflater.inflate(R.menu.menu_main_fragment, menu);
        // the navigation rail has its own search button
        menu.findItem(R.id.action_search).setVisible(!useNavigationRail);

        final ActionBar supportActionBar = activity.getSupportActionBar();
        if (supportActionBar != null) {
            supportActionBar.setDisplayHomeAsUpEnabled(false);
        }
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        if (item.getItemId() == R.id.action_search) {
            openSearch();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void openSearch() {
        try {
            NavigationHelper.openSearchFragment(getFM(),
                    ServiceHelper.getSelectedServiceId(activity), "");
        } catch (final Exception e) {
            ErrorUtil.showUiErrorSnackbar(this, "Opening search fragment", e);
        }
    }

    /*//////////////////////////////////////////////////////////////////////////
    // Navigation rail
    //////////////////////////////////////////////////////////////////////////*/

    private void initNavigationRail() {
        binding.mainTabLayout.setVisibility(View.GONE);
        binding.navigationRail.setVisibility(View.VISIBLE);
        final var pagerParams = (RelativeLayout.LayoutParams) binding.pager.getLayoutParams();
        pagerParams.addRule(RelativeLayout.END_OF, R.id.navigation_rail);
        binding.pager.setLayoutParams(pagerParams);
        binding.pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(final int position) {
                updateTitleForTab(position);
                updateNavigationRailSelection(position);
            }
        });
    }

    private void updateNavigationRailItems() {
        final boolean hadFocus = binding.navigationRail.hasFocus();
        binding.navigationRailItems.removeAllViews();
        addNavigationRailItem(R.drawable.ic_search, getString(R.string.search),
                v -> openSearch());
        for (int i = 0; i < tabsList.size(); i++) {
            final int position = i;
            final Tab tab = tabsList.get(i);
            addNavigationRailItem(tab.getTabIconRes(requireContext()), getTabLabel(tab),
                    v -> binding.pager.setCurrentItem(position, false));
        }
        // go to the mini player, which would otherwise only be reached at the end of a list
        binding.navigationRailItems.getChildAt(binding.navigationRailItems.getChildCount() - 1)
                .setOnKeyListener((v, keyCode, event) -> {
                    final View miniPlayer = activity.findViewById(R.id.overlay_metadata_layout);
                    return keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                            && event.getAction() == KeyEvent.ACTION_DOWN
                            && miniPlayer != null && miniPlayer.requestFocus();
                });
        updateNavigationRailSelection(binding.pager.getCurrentItem());
        if (hadFocus) {
            focusNavigationRail();
        }
    }

    private void addNavigationRailItem(@DrawableRes final int icon,
                                       final String label,
                                       final View.OnClickListener onClickListener) {
        final TvNavigationItemBinding item = TvNavigationItemBinding.inflate(getLayoutInflater(),
                binding.navigationRailItems, true);
        item.navigationItemIcon.setImageResource(icon);
        item.navigationItemLabel.setText(label);
        item.getRoot().setOnClickListener(onClickListener);
    }

    private void updateNavigationRailSelection(final int tabPosition) {
        for (int i = 0; i < tabsList.size(); i++) {
            // the first item is the search button
            binding.navigationRailItems.getChildAt(i + 1).setSelected(i == tabPosition);
        }
    }

    /**
     * Moves the focus to the item of the current tab.
     * @return whether the focus could be moved
     */
    private boolean focusNavigationRail() {
        final View item = binding.navigationRailItems
                .getChildAt(binding.pager.getCurrentItem() + 1);
        return item != null && item.requestFocus();
    }

    @Override
    public boolean onBackPressed() {
        // go to the navigation rail first, so that there is no need to scroll back to the top
        return useNavigationRail && binding != null && !binding.navigationRail.hasFocus()
                && focusNavigationRail();
    }

    /*//////////////////////////////////////////////////////////////////////////
    // Tabs
    //////////////////////////////////////////////////////////////////////////*/

    private void setupTabs() {
        tabsList.clear();
        tabsList.addAll(tabsManager.getTabs());

        if (pagerAdapter == null || !pagerAdapter.sameTabs(tabsList)) {
            pagerAdapter = new SelectedTabsPagerAdapter(requireContext(),
                    getChildFragmentManager(), tabsList);
        }

        binding.pager.setAdapter(null);
        binding.pager.setAdapter(pagerAdapter);

        updateTabsIconAndDescription();
        updateTitleForTab(binding.pager.getCurrentItem());

        hasTabsChanged = false;
    }

    private void updateTabsIconAndDescription() {
        if (useNavigationRail) {
            updateNavigationRailItems();
            return;
        }
        // the tabs are hidden if there is only one
        binding.bottomTabsSeparator.setVisibility(
                mainTabsPositionBottom && tabsList.size() > 1 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < tabsList.size(); i++) {
            final TabLayout.Tab tabToSet = binding.mainTabLayout.getTabAt(i);
            if (tabToSet != null) {
                final Tab tab = tabsList.get(i);
                if (mainTabsPositionBottom) {
                    tabToSet.setCustomView(R.layout.bottom_tab_item);
                    tabToSet.setText(getTabLabel(tab));
                } else {
                    tabToSet.setCustomView(null);
                    tabToSet.setText(null);
                }
                tabToSet.setIcon(tab.getTabIconRes(requireContext()));
                tabToSet.setContentDescription(tab.getTabName(requireContext()));
            }
        }
    }

    /**
     * @param tab the tab to get the label of
     * @return a name which is short enough to be shown below the icon of a tab
     */
    private String getTabLabel(final Tab tab) {
        return tab instanceof Tab.BookmarksTab
                ? getString(R.string.channel_tab_playlists)
                : tab.getTabName(requireContext());
    }

    private void updateTitleForTab(final int tabPosition) {
        setTitle(tabsList.get(tabPosition).getTabName(requireContext()));
    }

    public void commitPlaylistTabs() {
        pagerAdapter.getLocalPlaylistFragments()
                .stream()
                .forEach(LocalPlaylistFragment::saveImmediate);
    }

    private void updateTabLayoutPosition() {
        final ScrollableTabLayout tabLayout = binding.mainTabLayout;
        final ViewPager viewPager = binding.pager;
        final boolean bottom = mainTabsPositionBottom;

        // change layout params to make the tab layout appear either at the top or at the bottom
        final var tabParams = (RelativeLayout.LayoutParams) tabLayout.getLayoutParams();
        final var pagerParams = (RelativeLayout.LayoutParams) viewPager.getLayoutParams();

        tabParams.removeRule(bottom ? ALIGN_PARENT_TOP : ALIGN_PARENT_BOTTOM);
        tabParams.addRule(bottom ? ALIGN_PARENT_BOTTOM : ALIGN_PARENT_TOP);
        pagerParams.removeRule(bottom ? BELOW : ABOVE);
        pagerParams.addRule(bottom ? ABOVE : BELOW, R.id.main_tab_layout);
        tabParams.height = bottom
                ? getResources().getDimensionPixelSize(R.dimen.bottom_tabs_height)
                : ViewGroup.LayoutParams.WRAP_CONTENT;
        // at the bottom the selected tab is highlighted by the background of its icon instead
        tabLayout.setSelectedTabIndicator(bottom ? null : defaultTabIndicator);

        tabLayout.setLayoutParams(tabParams);
        viewPager.setLayoutParams(pagerParams);
        updateTabsIconAndDescription();
    }

    @Override
    public void onTabSelected(final TabLayout.Tab selectedTab) {
        if (DEBUG) {
            Log.d(TAG, "onTabSelected() called with: selectedTab = [" + selectedTab + "]");
        }
        updateTitleForTab(selectedTab.getPosition());
    }

    @Override
    public void onTabUnselected(final TabLayout.Tab tab) { }

    @Override
    public void onTabReselected(final TabLayout.Tab tab) {
        if (DEBUG) {
            Log.d(TAG, "onTabReselected() called with: tab = [" + tab + "]");
        }
        updateTitleForTab(tab.getPosition());
    }

    public static final class SelectedTabsPagerAdapter
            extends FragmentStatePagerAdapterMenuWorkaround {
        private final Context context;
        private final List<Tab> internalTabsList;
        /**
         * Keep reference to LocalPlaylistFragments, because their data can be modified by the user
         * during runtime and changes are not committed immediately. However, in some cases,
         * the changes need to be committed immediately by calling
         * {@link LocalPlaylistFragment#saveImmediate()}.
         * The fragments are removed when {@link LocalPlaylistFragment#onDestroy()} is called.
         */
        private final List<LocalPlaylistFragment> localPlaylistFragments = new ArrayList<>();

        private SelectedTabsPagerAdapter(final Context context,
                                         final FragmentManager fragmentManager,
                                         final List<Tab> tabsList) {
            super(fragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
            this.context = context;
            this.internalTabsList = new ArrayList<>(tabsList);
        }

        @NonNull
        @Override
        public Fragment getItem(final int position) {
            final Tab tab = internalTabsList.get(position);

            final Fragment fragment;
            try {
                fragment = tab.getFragment(context);
            } catch (final Throwable t) {
                return new BlankFragment(new ErrorInfo(t, UserAction.GETTING_MAIN_SCREEN_TAB,
                        "Tab " + tab.getClass().getSimpleName() + ":" + tab.getTabName(context)));
            }

            if (fragment instanceof BaseFragment) {
                ((BaseFragment) fragment).useAsFrontPage(true);
            }

            if (fragment instanceof LocalPlaylistFragment) {
                localPlaylistFragments.add((LocalPlaylistFragment) fragment);
            }

            return fragment;
        }

        public List<LocalPlaylistFragment> getLocalPlaylistFragments() {
            return localPlaylistFragments;
        }

        @Override
        public int getItemPosition(@NonNull final Object object) {
            // Causes adapter to reload all Fragments when
            // notifyDataSetChanged is called
            return POSITION_NONE;
        }

        @Override
        public int getCount() {
            return internalTabsList.size();
        }

        public boolean sameTabs(final List<Tab> tabsToCompare) {
            return internalTabsList.equals(tabsToCompare);
        }
    }
}
