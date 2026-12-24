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

import java.util.Collections;
import java.util.List;

/**
 * Horizontally scrolling account/game tab strip rendered inside the Hub view tree.
 *
 * This view only sends selection/close callbacks to its host. It never creates
 * an Activity, task, process, or MIDlet.
 */
public final class AccountTabStrip extends HorizontalScrollView {
    private static final int COLOR_ACTIVE = Color.rgb(94, 34, 43);
    private static final int COLOR_IDLE = Color.rgb(28, 33, 44);
    private static final int COLOR_BORDER = Color.rgb(78, 85, 99);
    private static final int COLOR_TEXT = Color.rgb(244, 246, 250);
    private static final int COLOR_MUTED = Color.rgb(185, 192, 204);

    private final LinearLayout tabRow;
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
        tabRow.setPadding(dp(2), dp(5), dp(2), dp(5));
        addView(tabRow, new LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setMinimumHeight(dp(50));
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setTabs(List<GameTab> tabs, long activeProfileId) {
        List<GameTab> safeTabs = tabs == null ? Collections.emptyList() : tabs;
        tabRow.removeAllViews();

        for (GameTab tab : safeTabs) {
            if (tab == null) continue;
            boolean active = tab.getProfileId() == activeProfileId;
            tabRow.addView(createTab(tab, active), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(40)));
        }

        if (activeProfileId > 0L) {
            post(() -> {
                View selected = findViewWithTag("profile:" + activeProfileId);
                if (selected != null) {
                    int left = selected.getLeft();
                    int right = selected.getRight();
                    int visibleLeft = getScrollX();
                    int visibleRight = visibleLeft + getWidth();
                    if (left < visibleLeft) smoothScrollTo(left, 0);
                    else if (right > visibleRight) smoothScrollTo(right - getWidth(), 0);
                }
            });
        }
    }

    private View createTab(GameTab tab, boolean active) {
        Context context = getContext();
        LinearLayout item = new LinearLayout(context);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(12), 0, dp(5), 0);
        item.setMinimumWidth(dp(112));
        item.setBackground(background(active));
        item.setTag("profile:" + tab.getProfileId());
        item.setClickable(true);
        item.setFocusable(true);
        item.setContentDescription(tab.getTitle() + (active ? ", selected tab" : ", tab"));
        item.setOnClickListener(v -> {
            Listener target = listener;
            if (target != null) target.onTabSelected(tab.getProfileId());
        });

        TextView title = new TextView(context);
        title.setText(tab.getTitle());
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(13);
        title.setSingleLine(true);
        title.setMaxWidth(dp(156));
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setGravity(Gravity.CENTER_VERTICAL);
        item.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView close = new TextView(context);
        close.setText("×");
        close.setTextSize(19);
        close.setTextColor(active ? COLOR_TEXT : COLOR_MUTED);
        close.setGravity(Gravity.CENTER);
        close.setMinWidth(dp(30));
        close.setMinimumHeight(dp(32));
        close.setFocusable(true);
        close.setClickable(true);
        close.setContentDescription("Close " + tab.getTitle() + " tab");
        close.setOnClickListener(v -> {
            Listener target = listener;
            if (target != null) target.onTabCloseRequested(tab.getProfileId());
        });
        item.addView(close, new LinearLayout.LayoutParams(dp(30), dp(34)));

        LinearLayout.LayoutParams spacing = (LinearLayout.LayoutParams) item.getLayoutParams();
        // The caller owns the outer tab spacing through margins added below.
        return item;
    }

    private GradientDrawable background(boolean active) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(active ? COLOR_ACTIVE : COLOR_IDLE);
        drawable.setCornerRadius(dp(10));
        drawable.setStroke(dp(1), active ? Color.rgb(190, 75, 88) : COLOR_BORDER);
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    public interface Listener {
        void onTabSelected(long profileId);
        void onTabCloseRequested(long profileId);
    }
}
