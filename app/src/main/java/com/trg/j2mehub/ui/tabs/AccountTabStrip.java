package com.trg.j2mehub.ui.tabs;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Incremental horizontally scrolling tab strip. Existing tab views are reused;
 * a selection change no longer removes and recreates every tab in the row.
 */
public final class AccountTabStrip extends HorizontalScrollView {
    private static final int COLOR_ACTIVE = Color.rgb(94, 34, 43);
    private static final int COLOR_IDLE = Color.rgb(28, 33, 44);
    private static final int COLOR_BORDER = Color.rgb(78, 85, 99);
    private static final int COLOR_TEXT = Color.rgb(244, 246, 250);
    private static final int COLOR_MUTED = Color.rgb(185, 192, 204);

    private final LinearLayout tabRow;
    private final Map<Long, TabItem> tabItems = new LinkedHashMap<>();
    private List<Long> lastOrder = Collections.emptyList();
    private long lastActiveProfileId;
    private Listener listener;

    public AccountTabStrip(Context context) {
        this(context, null);
    }

    public AccountTabStrip(Context context, AttributeSet attrs) {
        super(context, attrs);
        setHorizontalScrollBarEnabled(false);
        setFillViewport(false);
        setClipToPadding(false);
        setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);

        tabRow = new LinearLayout(context);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setGravity(Gravity.CENTER_VERTICAL);
        tabRow.setPadding(dp(2), dp(3), dp(2), dp(3));
        addView(tabRow, new LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setMinimumHeight(dp(42));
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setTabs(List<GameTab> tabs, long activeProfileId) {
        List<GameTab> safeTabs = tabs == null ? Collections.emptyList() : tabs;
        List<Long> nextOrder = new ArrayList<>(safeTabs.size());
        Set<Long> retained = new HashSet<>();
        for (GameTab tab : safeTabs) {
            if (tab == null) continue;
            nextOrder.add(tab.getProfileId());
            retained.add(tab.getProfileId());
        }

        // Remove only closed tabs. All remaining tab views keep their identity.
        for (Long existingId : new ArrayList<>(tabItems.keySet())) {
            if (!retained.contains(existingId)) {
                TabItem removed = tabItems.remove(existingId);
                if (removed != null) tabRow.removeView(removed.root);
            }
        }

        boolean orderChanged = !nextOrder.equals(lastOrder);
        boolean selectionChanged = activeProfileId != lastActiveProfileId;

        for (int i = 0; i < safeTabs.size(); i++) {
            GameTab tab = safeTabs.get(i);
            if (tab == null) continue;
            long profileId = tab.getProfileId();
            boolean active = profileId == activeProfileId;
            TabItem item = tabItems.get(profileId);
            if (item == null) {
                item = createTab(tab);
                tabItems.put(profileId, item);
                tabRow.addView(item.root, i, createLayoutParams());
                item.update(tab, active);
            } else {
                item.update(tab, active);
                int currentIndex = tabRow.indexOfChild(item.root);
                if (currentIndex != i) {
                    if (currentIndex >= 0) tabRow.removeViewAt(currentIndex);
                    tabRow.addView(item.root, Math.min(i, tabRow.getChildCount()),
                            createLayoutParams());
                }
            }
        }

        lastOrder = Collections.unmodifiableList(nextOrder);
        lastActiveProfileId = activeProfileId;
        if (activeProfileId > 0L && (orderChanged || selectionChanged)) {
            scrollToSelected(activeProfileId);
        }
    }

    private LinearLayout.LayoutParams createLayoutParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        params.setMargins(dp(2), 0, dp(2), 0);
        return params;
    }

    private TabItem createTab(GameTab tab) {
        Context context = getContext();
        LinearLayout item = new LinearLayout(context);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(8), 0, dp(3), 0);
        item.setMinimumWidth(dp(86));
        item.setBackground(background(false));
        item.setTag("profile:" + tab.getProfileId());
        item.setClickable(true);
        item.setFocusable(true);

        TextView title = new TextView(context);
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(11);
        title.setSingleLine(true);
        title.setMaxWidth(dp(108));
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setGravity(Gravity.CENTER_VERTICAL);
        item.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView close = new TextView(context);
        close.setText("×");
        close.setTextSize(17);
        close.setTextColor(COLOR_MUTED);
        close.setGravity(Gravity.CENTER);
        close.setMinWidth(dp(23));
        close.setMinimumHeight(dp(28));
        close.setFocusable(true);
        close.setClickable(true);
        item.addView(close, new LinearLayout.LayoutParams(dp(23), dp(30)));

        TabItem holder = new TabItem(tab.getProfileId(), item, title, close);
        item.setOnClickListener(v -> {
            Listener target = listener;
            if (target != null) target.onTabSelected(holder.profileId);
        });
        close.setOnClickListener(v -> {
            Listener target = listener;
            if (target != null) target.onTabCloseRequested(holder.profileId);
        });
        holder.update(tab, false);
        return holder;
    }

    private void scrollToSelected(long activeProfileId) {
        post(() -> {
            TabItem selected = tabItems.get(activeProfileId);
            if (selected == null) return;
            int left = selected.root.getLeft();
            int right = selected.root.getRight();
            int visibleLeft = getScrollX();
            int visibleRight = visibleLeft + getWidth();
            if (left < visibleLeft) {
                scrollTo(left, 0);
            } else if (right > visibleRight) {
                scrollTo(Math.max(0, right - getWidth()), 0);
            }
        });
    }

    private GradientDrawable background(boolean active) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(active ? COLOR_ACTIVE : COLOR_IDLE);
        drawable.setCornerRadius(dp(9));
        drawable.setStroke(dp(1), active ? Color.rgb(190, 75, 88) : COLOR_BORDER);
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private final class TabItem {
        final long profileId;
        final LinearLayout root;
        final TextView title;
        final TextView close;
        private boolean active;

        TabItem(long profileId, LinearLayout root, TextView title, TextView close) {
            this.profileId = profileId;
            this.root = root;
            this.title = title;
            this.close = close;
        }

        void update(GameTab tab, boolean nextActive) {
            if (!tab.getTitle().contentEquals(title.getText())) {
                title.setText(tab.getTitle());
            }
            root.setContentDescription(tab.getTitle()
                    + (nextActive ? ", selected tab" : ", tab"));
            close.setContentDescription("Close " + tab.getTitle() + " tab");
            if (active != nextActive) {
                active = nextActive;
                root.setBackground(background(nextActive));
                close.setTextColor(nextActive ? COLOR_TEXT : COLOR_MUTED);
            }
        }
    }

    public interface Listener {
        void onTabSelected(long profileId);
        void onTabCloseRequested(long profileId);
    }
}
