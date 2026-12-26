package com.trg.j2mehub;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.os.Bundle;
import android.os.Message;
import android.os.Messenger;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.trg.j2mehub.data.AccountProfile;
import com.trg.j2mehub.data.AccountProfileRules;
import com.trg.j2mehub.data.AccountStore;
import com.trg.j2mehub.data.ProfileLibraryQuery;
import com.trg.j2mehub.data.GameAsset;
import com.trg.j2mehub.data.GameVault;
import com.trg.j2mehub.data.VaultGame;
import com.trg.j2mehub.data.ProfileSettings;
import com.trg.j2mehub.engine.J2meEngineBridge;
import com.trg.j2mehub.engine.IntegratedJ2meEngineBridge;
import com.trg.j2mehub.runtime.SessionLanePool;
import com.trg.j2mehub.runtime.SessionLeaseToken;
import com.trg.j2mehub.runtime.SessionSurfaceProtocol;
import com.trg.j2mehub.ui.tabs.AccountTabStrip;
import com.trg.j2mehub.ui.tabs.GameTab;
import com.trg.j2mehub.ui.tabs.GameTabController;
import com.trg.j2mehub.runtime.SessionProcessManager;
import com.trg.j2mehub.runtime.SessionRecoveryStore;
import com.trg.j2mehub.runtime.SessionStorageLayout;
import ru.playsoftware.j2meloader.R;
import ru.woesss.j2me.installer.HubEngineInstaller;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** First standalone J2ME Hub screen: profile library and per-profile JAR linking. */
public final class MainActivity extends Activity {
    private static final int REQUEST_IMPORT_VAULT_JAR = 4106;
    private static final int REQUEST_EXPORT_PROFILE = 4102;
    private static final int REQUEST_IMPORT_BACKUP = 4103;
    private static final int REQUEST_EXPORT_DIAGNOSTICS = 4104;
    private static final int REQUEST_POST_NOTIFICATIONS = 4105;
    private static final int PAGE_HOME = 0;
    private static final int PAGE_PROFILES = 1;
    private static final int PAGE_VAULT = 2;
    private static final int PAGE_TOOLS = 3;
    private static final int BG = Color.rgb(9, 11, 16);
    private static final int PANEL = Color.rgb(20, 24, 33);
    private static final int PANEL_ALT = Color.rgb(28, 33, 44);
    private static final int FG = Color.rgb(244, 246, 250);
    private static final int MUTED = Color.rgb(157, 166, 181);
    private static final int ACCENT = Color.rgb(214, 75, 85);
    private static final int GOLD = Color.rgb(222, 190, 111);
    private static final String TAB_PREFS = "hub_tabs";
    private static final String TAB_LIST_KEY = "tabs";
    private static final String ACTIVE_TAB_KEY = "active_profile";

    private AccountStore accountStore;
    private J2meEngineBridge engineBridge;
    private long backupTargetProfileId = -1L;
    private SessionProcessManager sessionProcessManager;
    private SessionRecoveryStore sessionRecoveryStore;
    private com.trg.j2mehub.runtime.SessionHealthStore sessionHealthStore;
    private com.trg.j2mehub.runtime.SessionControlStore sessionControlStore;
    private TextView activeSessionSummary;
    private TextView storageSummary;
    private TextView vaultSummary;
    private AlertDialog vaultImportProgress;
    private LinearLayout headerBar;
    private Button sessionModeButton;
    private LinearLayout accountActionBar;
    private Button pageBackButton;
    private Button deleteSelectedButton;
    private TextView openTabsCountView;
    private TextView allocatedWorkersCountView;
    private final Set<Long> selectedProfileIds = new HashSet<>();
    private String activeGroupFilter = "";
    private String profileSearchQuery = "";
    private ProfileLibraryQuery.SortMode profileSortMode = ProfileLibraryQuery.SortMode.RECENT;
    private Button profileSortButton;
    private Button groupFilterButton;
    private int visibleProfileCount = 20;
    private boolean bulkStoppingSessions;
    private final Set<Long> launchesInProgress = new HashSet<>();
    private final Set<Long> pendingSurfaceProfiles = new HashSet<>();
    private final ExecutorService importExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final GameTabController tabController = new GameTabController();
    private final Map<Long, SurfaceView> sessionSurfaces = new HashMap<>();
    private final Set<Long> readySessionSurfaces = new HashSet<>();
    private final Set<Long> attachedSessionSurfaces = new HashSet<>();
    private final Map<Long, String> appliedSessionSettings = new HashMap<>();
    private final Map<Long, AccountProfile> profileCache = new HashMap<>();
    private Set<Long> liveProfileIds = java.util.Collections.emptySet();
    private boolean profileCacheInitialized;
    private long effectiveForegroundProfileId;
    private long visibleSurfaceProfileId;
    private AccountTabStrip tabStrip;
    private SurfaceView sessionSurface;
    private FrameLayout sessionSurfaceFrame;
    private LinearLayout profileCardsContainer;
    private TextView profileCountView;
    private FrameLayout pageContainer;
    private final boolean[] pageBuilt = new boolean[4];
    private LinearLayout bottomNavigation;
    private final TextView[] navigationItems = new TextView[4];
    private int selectedPage = PAGE_HOME;
    private TextView homeProfilesValue;
    private TextView homeSessionsValue;
    private TextView homeVaultValue;
    private LinearLayout sessionDock;
    private LinearLayout vaultGamesContainer;
    private final Messenger surfaceMessenger = new Messenger(
            new Handler(Looper.getMainLooper(), this::handleSurfaceMessage));

    @Override
    @SuppressLint("SourceLockedOrientationActivity")
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        accountStore = new AccountStore(this);
        engineBridge = new IntegratedJ2meEngineBridge();
        sessionProcessManager = new SessionProcessManager(this);
        sessionRecoveryStore = new SessionRecoveryStore(this);
        sessionHealthStore = new com.trg.j2mehub.runtime.SessionHealthStore(this);
        sessionControlStore = new com.trg.j2mehub.runtime.SessionControlStore(this);
        restoreTabState();
        // Always cold-start into the account manager. Saved tabs remain in the
        // strip model and their workers are resumed only when the user opens one.
        tabController.minimize();
        persistTabState();
        renderScreen();
        handleScheduledLaunch(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateLiveProfileSnapshot();
        applyActiveSurface();
        refreshSessionCapacityCard();
        refreshGameVaultCard();
    }


    @Override
    protected void onDestroy() {
        dismissVaultImportProgress();
        importExecutor.shutdown();
        if (accountStore != null) {
            accountStore.close();
            accountStore = null;
        }
        super.onDestroy();
    }

    private void renderScreen() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(10), dp(14), dp(8));
        shell.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        headerBar = header;
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), dp(2), dp(4), dp(4));
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.addView(text("J2ME HUB", 17, FG, true));
        TextView subtitle = text("Manage your game accounts", 10, MUTED, false);
        addTop(brand, subtitle, 1);
        header.addView(brand, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pageBackButton = button("Accounts", PANEL_ALT, FG);
        pageBackButton.setContentDescription("Back to accounts");
        pageBackButton.setTextSize(10);
        pageBackButton.setOnClickListener(v -> showPage(PAGE_PROFILES));
        pageBackButton.setVisibility(View.GONE);
        LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        backParams.leftMargin = dp(6);
        header.addView(pageBackButton, backParams);
        shell.addView(header);
        accountActionBar = buildAccountActionBar();
        shell.addView(accountActionBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // The tab strip and one visible game surface live together in game mode.
        // The account manager hides the whole dock while background workers keep running.
        sessionDock = buildPersistentSessionDock();
        LinearLayout.LayoutParams dockParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dockParams.bottomMargin = dp(4);
        shell.addView(sessionDock, dockParams);

        pageContainer = new FrameLayout(this);
        LinearLayout.LayoutParams pageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        pageParams.topMargin = dp(4);
        shell.addView(pageContainer, pageParams);

        for (int page = 0; page < 4; page++) {
            pageContainer.addView(new View(this), new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        pageBuilt[PAGE_HOME] = true;
        bottomNavigation = null;
        setContentView(shell);
        showPage(PAGE_PROFILES);
    }

    private LinearLayout buildAccountActionBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setGravity(Gravity.CENTER_HORIZONTAL);
        bar.setPadding(0, dp(2), 0, dp(4));

        LinearLayout primaryActions = new LinearLayout(this);
        primaryActions.setOrientation(LinearLayout.HORIZONTAL);
        primaryActions.setGravity(Gravity.CENTER_VERTICAL);

        Button games = toolbarButton("Games", Color.rgb(186, 104, 28));
        games.setContentDescription("Open Game Vault");
        games.setOnClickListener(v -> showPage(PAGE_VAULT));
        addToolbarItem(primaryActions, games);

        Button tools = toolbarButton("Tools", Color.rgb(109, 59, 205));
        tools.setOnClickListener(v -> showPage(PAGE_TOOLS));
        addToolbarItem(primaryActions, tools);

        Button add = toolbarButton("+ Account", Color.rgb(25, 155, 82));
        add.setOnClickListener(v -> showAddProfileDialog());
        addToolbarItem(primaryActions, add);
        bar.addView(primaryActions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        deleteSelectedButton = button("Delete selected accounts",
                Color.rgb(112, 43, 49), Color.rgb(255, 225, 226));
        deleteSelectedButton.setTextSize(11);
        deleteSelectedButton.setOnClickListener(v -> confirmDeleteSelected());
        addTop(bar, deleteSelectedButton, 5);
        updateDeleteSelectedButton();
        return bar;
    }

    private Button toolbarButton(String label, int color) {
        Button item = button(label, color, FG);
        item.setTextSize(10);
        item.setMinWidth(0);
        item.setMinimumWidth(0);
        item.setPadding(dp(2), 0, dp(2), 0);
        item.setSingleLine(true);
        return item;
    }

    private void addToolbarItem(LinearLayout parent, Button item) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(40), 1f);
        params.setMargins(dp(2), 0, dp(2), 0);
        parent.addView(item, params);
    }

    private LinearLayout buildPersistentSessionDock() {
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setPadding(dp(4), dp(3), dp(4), dp(3));
        dock.setBackground(roundRect(PANEL, dp(10)));

        LinearLayout tabToolbar = new LinearLayout(this);
        tabToolbar.setGravity(Gravity.CENTER_VERTICAL);
        sessionModeButton = button("Accounts", PANEL_ALT, FG);
        sessionModeButton.setTextSize(9);
        sessionModeButton.setMinWidth(0);
        sessionModeButton.setMinimumWidth(0);
        sessionModeButton.setPadding(dp(4), 0, dp(4), 0);
        sessionModeButton.setContentDescription("Return to the account list without stopping this game");
        sessionModeButton.setOnClickListener(v -> minimizeActiveTab());
        LinearLayout.LayoutParams managerParams = new LinearLayout.LayoutParams(dp(88), dp(34));
        managerParams.setMargins(dp(2), 0, dp(4), 0);
        tabToolbar.addView(sessionModeButton, managerParams);

        tabStrip = new AccountTabStrip(this);
        tabStrip.setListener(new AccountTabStrip.Listener() {
            @Override
            public void onTabSelected(long profileId) {
                selectProfileTab(profileId);
            }

            @Override
            public void onTabCloseRequested(long profileId) {
                closeProfileTab(profileId);
            }
        });
        tabToolbar.addView(tabStrip, new LinearLayout.LayoutParams(0, dp(42), 1f));
        dock.addView(tabToolbar);

        sessionSurfaceFrame = new FrameLayout(this);
        sessionSurfaceFrame.setBackground(roundRect(Color.BLACK, dp(10)));
        LinearLayout.LayoutParams surfaceParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        surfaceParams.topMargin = dp(3);
        dock.addView(sessionSurfaceFrame, surfaceParams);
        sessionDock = dock;
        dock.setVisibility(View.GONE);
        return dock;
    }

        private ScrollView createPageScroll() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(BG);
        return scroll;
    }

    private LinearLayout createPageBody(ScrollView scroll) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(2), dp(6), dp(2), dp(18));
        scroll.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return body;
    }

    private View buildPageHeading(String heading, String description) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.addView(text(heading, 22, FG, true));
        TextView detail = text(description, 12, MUTED, false);
        detail.setLineSpacing(dp(2), 1f);
        addTop(block, detail, 3);
        return block;
    }

    private View buildHomePage() {
        ScrollView scroll = createPageScroll();
        LinearLayout body = createPageBody(scroll);
        addTop(body, buildPageHeading("Home", "Your account and game hub."), 0);
        addTop(body, buildHomeOverviewCard(), 12);

        LinearLayout quickActions = panel();
        quickActions.addView(text("QUICK ACTIONS", 10, GOLD, true));
        Button create = button("Create profile", ACCENT, FG);
        create.setOnClickListener(v -> showAddProfileDialog());
        addTop(quickActions, create, 9);
        Button importJar = button("Import & Convert JAR", PANEL_ALT, FG);
        importJar.setOnClickListener(v -> openVaultJarPicker());
        addTop(quickActions, importJar, 7);
        addTop(body, quickActions, 14);

        LinearLayout help = panel();
        help.addView(text("Simple navigation", 15, FG, true));
        addTop(help, text(
                "Use Profiles to manage accounts, Game Vault to prepare and reuse JAR files, and Tools for session controls and diagnostics. Active games stay in the panel above while you move between sections.",
                12, MUTED, false), 5);
        addTop(body, help, 10);
        return scroll;
    }

    private View buildHomeOverviewCard() {
        LinearLayout card = panel();
        LinearLayout metrics = new LinearLayout(this);
        metrics.setGravity(Gravity.CENTER_VERTICAL);
        homeSessionsValue = text("0", 20, FG, true);
        homeProfilesValue = text("0", 20, FG, true);
        homeVaultValue = text("0/0", 20, FG, true);
        addHomeMetric(metrics, "RUNNING", homeSessionsValue);
        addHomeMetric(metrics, "PROFILES", homeProfilesValue);
        addHomeMetric(metrics, "VAULT READY", homeVaultValue);
        card.addView(metrics);
        refreshHomeOverview();
        return card;
    }

    private void addHomeMetric(LinearLayout parent, String label, TextView value) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.addView(value);
        TextView caption = text(label, 9, MUTED, true);
        caption.setGravity(Gravity.CENTER);
        addTop(item, caption, 3);
        parent.addView(item, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private void refreshHomeOverview() {
        if (homeSessionsValue != null && sessionProcessManager != null) {
            homeSessionsValue.setText(String.valueOf(sessionProcessManager.getReservedSessionCount()));
        }
        if (homeProfilesValue != null && accountStore != null) {
            homeProfilesValue.setText(String.valueOf(accountStore.getAll().size()));
        }
    }

    private View buildProfilesPage() {
        ScrollView scroll = createPageScroll();
        LinearLayout body = createPageBody(scroll);
        addTop(body, buildSectionHeader(), 0);
        addTop(body, buildSummary(0), 9);
        profileCardsContainer = new LinearLayout(this);
        profileCardsContainer.setOrientation(LinearLayout.VERTICAL);
        addTop(body, profileCardsContainer, 8);
        return scroll;
    }

    private View buildVaultPage() {
        ScrollView scroll = createPageScroll();
        LinearLayout body = createPageBody(scroll);
        addTop(body, buildPageHeading("Game Vault",
                "Import and prepare each JAR once. Reuse it across profiles."), 0);
        addTop(body, buildGameVaultCard(), 14);
        addTop(body, text("GAMES IN YOUR VAULT", 11, GOLD, true), 18);
        vaultGamesContainer = new LinearLayout(this);
        vaultGamesContainer.setOrientation(LinearLayout.VERTICAL);
        addTop(body, vaultGamesContainer, 8);
        return scroll;
    }

    private View buildToolsPage() {
        ScrollView scroll = createPageScroll();
        LinearLayout body = createPageBody(scroll);
        addTop(body, buildPageHeading("Memory & Tools",
                "Storage usage, session controls and engine information."), 0);
        addTop(body, buildSessionManagerCard(), 14);
        addTop(body, buildEngineCard(), 12);
        return scroll;
    }

    private LinearLayout buildBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(5), dp(5), dp(5), dp(5));
        nav.setBackground(roundRect(PANEL, dp(16)));
        String[] labels = {"Home", "Profiles", "Vault", "Tools"};
        for (int i = 0; i < labels.length; i++) {
            final int page = i;
            TextView item = text(labels[i], 12, MUTED, true);
            item.setGravity(Gravity.CENTER);
            item.setFocusable(true);
            item.setContentDescription(labels[i] + " page");
            item.setBackground(roundRect(PANEL, dp(12)));
            item.setOnClickListener(v -> showPage(page));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            params.setMargins(dp(3), 0, dp(3), 0);
            nav.addView(item, params);
            navigationItems[i] = item;
        }
        return nav;
    }

    private void showPage(int page) {
        if (pageContainer == null || page < PAGE_HOME || page > PAGE_TOOLS) return;
        ensurePageBuilt(page);
        selectedPage = page;
        for (int i = 0; i < pageContainer.getChildCount(); i++) {
            pageContainer.getChildAt(i).setVisibility(i == page ? View.VISIBLE : View.GONE);
        }
        if (accountActionBar != null) {
            accountActionBar.setVisibility(page == PAGE_PROFILES
                    && !tabController.isMaximized() ? View.VISIBLE : View.GONE);
        }
        if (pageBackButton != null) {
            pageBackButton.setVisibility(page != PAGE_PROFILES
                    && !tabController.isMaximized() ? View.VISIBLE : View.GONE);
        }
        if (page == PAGE_HOME || page == PAGE_PROFILES) {
            refreshTabs();
            refreshHomeOverview();
            refreshProfileCards();
        } else if (page == PAGE_VAULT) {
            refreshGameVaultCard();
        } else if (page == PAGE_TOOLS) {
            refreshSessionCapacityCard();
        }
        applyGamePresentation();
    }

    private void ensurePageBuilt(int page) {
        if (pageBuilt[page]) return;
        View content;
        if (page == PAGE_PROFILES) {
            content = buildProfilesPage();
        } else if (page == PAGE_VAULT) {
            content = buildVaultPage();
        } else if (page == PAGE_TOOLS) {
            content = buildToolsPage();
        } else {
            content = new View(this);
        }
        pageContainer.removeViewAt(page);
        pageContainer.addView(content, page, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pageBuilt[page] = true;
    }

    private View buildGameVaultCard() {
        LinearLayout card = panel();
        vaultSummary = text("", 14, FG, true);
        card.addView(vaultSummary);
        addTop(card, text(
                "Convert once, then assign the same ready game to multiple profiles.",
                12, MUTED, false), 5);
        Button add = button("Import & Convert JAR", ACCENT, FG);
        add.setOnClickListener(v -> openVaultJarPicker());
        addTop(card, add, 10);
        return card;
    }

    private View buildVaultEntryCard(VaultGame game) {
        LinearLayout card = panel();
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = text(game.title, 15, FG, true);
        heading.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        boolean ready = game.isSelectable();
        TextView status = text(ready ? "READY" : "NEEDS CONVERSION",
                9, ready ? Color.rgb(116, 214, 157) : GOLD, true);
        status.setPadding(dp(8), dp(5), dp(8), dp(5));
        status.setBackground(roundRect(PANEL_ALT, dp(16)));
        heading.addView(status);
        card.addView(heading);
        addTop(card, text(game.asset.fileName + "  ·  " + formatSize(game.asset.sizeBytes),
                11, MUTED, false), 6);
        Button details = button("View game details", PANEL_ALT, FG);
        details.setOnClickListener(v -> showVaultGameDetails(game));
        addTop(card, details, 9);
        return card;
    }

    private void refreshGameVaultCard() {
        if (vaultSummary == null && vaultGamesContainer == null && homeVaultValue == null) return;
        try {
            List<VaultGame> games = getVaultGames();
            int ready = 0;
            for (VaultGame game : games) if (game.isSelectable()) ready++;
            if (vaultSummary != null) {
                vaultSummary.setText(getString(R.string.vault_summary, ready, games.size()));
            }
            if (homeVaultValue != null) homeVaultValue.setText(getString(R.string.vault_ready_count, ready, games.size()));
            if (vaultGamesContainer != null) {
                vaultGamesContainer.removeAllViews();
                if (games.isEmpty()) {
                    LinearLayout empty = panel();
                    empty.addView(text("Your Game Vault is empty", 16, FG, true));
                    addTop(empty, text("Import a JAR to prepare it for your profiles.",
                            12, MUTED, false), 5);
                    Button importButton = button("Import first JAR", ACCENT, FG);
                    importButton.setOnClickListener(v -> openVaultJarPicker());
                    addTop(empty, importButton, 10);
                    addTop(vaultGamesContainer, empty, 0);
                } else {
                    for (VaultGame game : games) {
                        addTop(vaultGamesContainer, buildVaultEntryCard(game), 9);
                    }
                }
            }
        } catch (Exception error) {
            if (vaultSummary != null) vaultSummary.setText(getString(R.string.vault_summary_error));
            if (homeVaultValue != null) homeVaultValue.setText(R.string.value_unavailable);
            if (vaultGamesContainer != null) {
                vaultGamesContainer.removeAllViews();
                addTop(vaultGamesContainer,
                        text("Unable to load Game Vault: " + safeMessage(error), 12, MUTED, false), 0);
            }
        }
    }

    private List<VaultGame> getVaultGames() throws java.io.IOException {
        GameVault vault = new GameVault(this);
        if (accountStore != null) {
            for (AccountProfile profile : accountStore.getAll()) {
                if (!profile.hasPrivateJarCopy()) continue;
                try {
                    vault.registerExistingAsset(new GameAsset(profile.jarAssetSha256,
                            profile.jarFilePath, profile.jarFileName, profile.jarSizeBytes),
                            profile.gameTitle);
                } catch (java.io.IOException ignored) {
                    // A stale profile reference is reported on its profile card and can be relinked.
                }
            }
        }
        return vault.listGames();
    }

    private void openVaultJarPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/java-archive", "application/java",
                "application/x-java-archive", "application/octet-stream"
        });
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_IMPORT_VAULT_JAR);
        } catch (Exception error) {
            Toast.makeText(this, "No file picker is available on this device.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showGameVaultLibraryDialog() {
        final List<VaultGame> games;
        try {
            games = getVaultGames();
        } catch (Exception error) {
            Toast.makeText(this, "Unable to read Game Vault: " + safeMessage(error),
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (games.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Game Vault is empty")
                    .setMessage("Import a .jar file here. J2ME Hub will validate and convert it once before it can be selected by profiles.")
                    .setNegativeButton("Close", null)
                    .setPositiveButton("Import JAR", (dialog, which) -> openVaultJarPicker())
                    .show();
            return;
        }
        String[] labels = new String[games.size()];
        for (int i = 0; i < games.size(); i++) {
            VaultGame game = games.get(i);
            labels[i] = getString(R.string.vault_game_row, game.title, game.asset.fileName,
                    formatSize(game.asset.sizeBytes),
                    game.isSelectable() ? getString(R.string.vault_ready) : getString(R.string.vault_needs_conversion));
        }
        new AlertDialog.Builder(this)
                .setTitle("Game Vault")
                .setItems(labels, (dialog, which) -> showVaultGameDetails(games.get(which)))
                .setNegativeButton("Close", null)
                .setPositiveButton("Import JAR", (dialog, which) -> openVaultJarPicker())
                .show();
    }

    private void showVaultGameDetails(VaultGame game) {
        if (game == null) return;
        String details = getString(R.string.vault_game_details, game.title, game.vendor,
                game.version, game.asset.fileName, formatSize(game.asset.sizeBytes),
                game.isSelectable() ? getString(R.string.vault_ready) : getString(R.string.vault_needs_conversion));
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(game.title)
                .setMessage(details)
                .setPositiveButton(game.isSelectable() ? "Done" : "Convert now", (dialog, which) -> {
                    if (!game.isSelectable()) convertVaultGameAsync(game.asset, game.title, null);
                })
                .setNegativeButton("Close", null);
        boolean assigned = false;
        for (AccountProfile profile : accountStore.getAll()) {
            if (game.asset.sha256.equals(profile.jarAssetSha256)) {
                assigned = true;
                break;
            }
        }
        boolean anyWorkerReserved = sessionProcessManager != null
                && sessionProcessManager.getReservedSessionCount() > 0;
        if (!assigned && !anyWorkerReserved) {
            builder.setNeutralButton("Delete from Vault", (dialog, which) -> {
                new AlertDialog.Builder(this)
                        .setTitle("Delete Vault game?")
                        .setMessage("The source JAR and converted files will be deleted from Game Vault.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (confirm, selected) -> {
                            try {
                                new GameVault(this).deleteGame(game.asset.sha256, accountStore.getAll());
                                refreshGameVaultCard();
                                Toast.makeText(this, "Game removed from Vault.", Toast.LENGTH_SHORT).show();
                            } catch (Exception error) {
                                Toast.makeText(this, safeMessage(error), Toast.LENGTH_LONG).show();
                            }
                        })
                        .show();
            });
        }
        builder.show();
    }

    private void convertVaultGameAsync(GameAsset asset, String fallbackTitle,
                                       VaultGameSelectionListener afterReady) {
        showVaultImportProgress();
        importExecutor.execute(() -> {
            Exception failure = null;
            VaultGame prepared = null;
            try {
                prepared = prepareVaultGame(new GameVault(getApplicationContext()), asset, fallbackTitle);
            } catch (Exception error) {
                failure = error;
            }
            VaultGame result = prepared;
            Exception error = failure;
            mainHandler.post(() -> {
                dismissVaultImportProgress();
                if (isFinishing() || isDestroyed()) return;
                refreshGameVaultCard();
                if (error != null) {
                    Toast.makeText(this, "Game conversion failed: " + safeMessage(error),
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Game is ready in Game Vault. Profiles can reuse this conversion.",
                            Toast.LENGTH_LONG).show();
                    if (afterReady != null) afterReady.onSelected(result);
                }
            });
        });
    }

    private VaultGame prepareVaultGame(GameVault vault, GameAsset asset,
                                       String fallbackTitle) throws Exception {
        GameAsset registered = vault.registerExistingAsset(asset, fallbackTitle);
        VaultGame current = vault.getGame(registered.sha256);
        if (current != null && current.isSelectable()) return current;
        File preparedRoot = vault.getPreparedGameRoot(registered.sha256);
        HubEngineInstaller.InstalledGame converted = HubEngineInstaller.installJar(
                (Application) getApplication(), preparedRoot, new File(registered.filePath));
        vault.savePreparedGame(registered, converted.title, converted.vendor,
                converted.version, converted.appPath);
        VaultGame ready = vault.getGame(registered.sha256);
        if (ready == null || !ready.isSelectable()) {
            throw new java.io.IOException("Converted game is not available in Game Vault.");
        }
        return ready;
    }

    private void showVaultImportProgress() {
        dismissVaultImportProgress();
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(24), dp(18), dp(24), dp(16));
        addTop(container, text(getString(R.string.vault_conversion_wait), 13, FG, false), 0);
        ProgressBar progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        addTop(container, progress, 14);
        vaultImportProgress = new AlertDialog.Builder(this)
                .setTitle("Game Vault")
                .setView(container)
                .setCancelable(false)
                .create();
        vaultImportProgress.show();
    }

    private void dismissVaultImportProgress() {
        if (vaultImportProgress != null && vaultImportProgress.isShowing()) {
            vaultImportProgress.dismiss();
        }
        vaultImportProgress = null;
    }

    private interface VaultGameSelectionListener {
        void onSelected(VaultGame game);
    }

    private void showVaultGamePicker(VaultGameSelectionListener listener) {
        final List<VaultGame> games;
        try {
            games = getVaultGames();
        } catch (Exception error) {
            Toast.makeText(this, "Unable to read Game Vault: " + safeMessage(error),
                    Toast.LENGTH_LONG).show();
            return;
        }
        List<VaultGame> ready = new java.util.ArrayList<>();
        for (VaultGame game : games) if (game.isSelectable()) ready.add(game);
        if (ready.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("No converted Vault games")
                    .setMessage("Import and convert a JAR in Game Vault first. A profile can only select a ready Vault game.")
                    .setNegativeButton("Close", null)
                    .setPositiveButton("Open Game Vault", (dialog, which) -> openVaultJarPicker())
                    .show();
            return;
        }
        String[] labels = new String[ready.size()];
        for (int i = 0; i < ready.size(); i++) {
            VaultGame game = ready.get(i);
            labels[i] = getString(R.string.vault_game_row, game.title, game.asset.fileName,
                    formatSize(game.asset.sizeBytes), getString(R.string.vault_ready));
        }
        new AlertDialog.Builder(this)
                .setTitle("Choose game from Game Vault")
                .setItems(labels, (dialog, which) -> {
                    if (listener != null) listener.onSelected(ready.get(which));
                })
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Manage Vault", (dialog, which) -> showGameVaultLibraryDialog())
                .setPositiveButton("Import JAR", (dialog, which) -> openVaultJarPicker())
                .show();
    }

    private void selectVaultGameForProfile(long profileId, VaultGame game) {
        AccountProfile profile = findProfile(profileId);
        if (profile == null || game == null || !game.isSelectable()) return;
        Runnable assign = () -> {
            int changed = accountStore.setGameAsset(profile.id, game.title, game.asset);
            if (changed > 0) {
                refreshProfileCards();
                refreshGameVaultCard();
                Toast.makeText(this, "Game Vault entry assigned to " + profile.displayName + ".",
                        Toast.LENGTH_SHORT).show();
            }
        };
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profile.id);
        boolean live = lane != null && sessionProcessManager.isProcessAlive(lane);
        if (live || tabController.isOpen(profile.id)) {
            new AlertDialog.Builder(this)
                    .setTitle("Change this profile's game?")
                    .setMessage("The current tab will close. This profile's RMS and session data will be kept.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Change game", (dialog, which) -> {
                        if (tabController.isOpen(profile.id)) {
                            closeProfileTab(profile.id);
                        } else {
                            long generation = sessionProcessManager.getGeneration(lane, profile.id);
                            sessionRecoveryStore.markStopped(profile.id);
                            sessionControlStore.clear(profile.id);
                            com.trg.j2mehub.runtime.MacroStore.abortRecording(this, profile.id);
                            attachedSessionSurfaces.remove(profile.id);
                            resetSessionSurface(profile.id);
                            Intent close = new Intent(SessionSurfaceProtocol.ACTION_CLOSE_SESSION)
                                    .setPackage(getPackageName())
                                    .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profile.id)
                                    .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation);
                            sendBroadcast(close);
                        }
                        assign.run();
                    })
                    .show();
        } else {
            assign.run();
        }
    }

    private View buildSessionManagerCard() {
        LinearLayout card = panel();
        card.addView(text("ACTIVE GAME SESSIONS", 11, GOLD, true));
        activeSessionSummary = text("", 13, FG, true);
        addTop(card, activeSessionSummary, 6);
        storageSummary = text("", 11, MUTED, false);
        addTop(card, storageSummary, 3);
        TextView detail = text(
                "Each profile runs in its own isolated Android worker process. No automatic RAM or thermal concurrency cap is applied; actual stability depends on device resources and Android process management.",
                11, MUTED, false);
        detail.setLineSpacing(dp(3), 1f);
        addTop(card, detail, 4);
        TextView compatibility = text(
                com.trg.j2mehub.runtime.CompatibilityAdvisor.currentMessage(),
                10, MUTED, false);
        compatibility.setLineSpacing(dp(2), 1f);
        addTop(card, compatibility, 4);
        Button resumeSelected = button("Resume selected game tab", PANEL_ALT, FG);
        resumeSelected.setOnClickListener(v -> resumeSelectedSession());
        addTop(card, resumeSelected, 6);
        Button emergency = button("Emergency stop all sessions", Color.rgb(75, 31, 38),
                Color.rgb(255, 214, 216));
        emergency.setOnClickListener(v -> confirmEmergencyStop());
        addTop(card, emergency, 6);
        Button cleanup = button("Clean temporary Vault files", PANEL_ALT, FG);
        cleanup.setOnClickListener(v -> showVaultCleanupDialog());
        addTop(card, cleanup, 6);
        Button diagnostics = button("Export diagnostics report", PANEL_ALT, FG);
        diagnostics.setOnClickListener(v -> openDiagnosticsExporter());
        addTop(card, diagnostics, 6);
        refreshSessionCapacityCard();
        return card;
    }

    private void refreshSessionCapacityCard() {
        if (activeSessionSummary == null || sessionProcessManager == null) return;
        updateLiveProfileSnapshot();
        refreshCompactSummary(accountStore == null ? 0 : accountStore.getAll().size());
        int active = sessionProcessManager.getReservedSessionCount();
        activeSessionSummary.setText(getString(R.string.session_active_count, active));
        long vaultBytes = com.trg.j2mehub.data.VaultStorageManager.getVaultBytes(this);
        long sessionBytes = com.trg.j2mehub.data.VaultStorageManager.getSessionBytes(this);
        if (storageSummary != null) {
            storageSummary.setText(getString(R.string.storage_summary,
                    formatSize(vaultBytes), formatSize(sessionBytes)));
        }
    }

    private void confirmEmergencyStop() {
        new AlertDialog.Builder(this)
                .setTitle("Emergency stop all games?")
                .setMessage("All live game workers will close and their auto-recovery flags will be cleared. Saved profiles, JARs, RMS, and game data will remain.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Stop all", (dialog, which) -> stopAllSessions())
                .show();
    }

    private void stopAllSessions() {
        bulkStoppingSessions = true;
        try {
            java.util.ArrayList<Long> ids = new java.util.ArrayList<>(
                    sessionRecoveryStore.getRecoverableProfiles());
            for (GameTab tab : tabController.getTabs()) {
                if (!ids.contains(tab.getProfileId())) ids.add(tab.getProfileId());
            }
            for (Long profileId : ids) {
                if (tabController.isOpen(profileId)) {
                    closeProfileTab(profileId);
                    continue;
                }
                SessionLanePool.Lane lane = sessionProcessManager.findLane(profileId);
                long generation = lane == null ? 0L
                        : sessionProcessManager.getGeneration(lane, profileId);
                Intent close = new Intent(SessionSurfaceProtocol.ACTION_CLOSE_SESSION)
                        .setPackage(getPackageName())
                        .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId)
                        .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation);
                sendBroadcast(close);
                sessionRecoveryStore.markStopped(profileId);
                sessionControlStore.clear(profileId);
                attachedSessionSurfaces.remove(profileId);
                resetSessionSurface(profileId);
            }
            tabController.closeAll();
            persistTabState();
            refreshTabs();
            refreshProfileCards();
        } finally {
            bulkStoppingSessions = false;
        }
        Toast.makeText(this, "Emergency stop sent. Saved profiles and game data were kept.",
                Toast.LENGTH_LONG).show();
    }

    private void showVaultCleanupDialog() {
        long vaultBytes = com.trg.j2mehub.data.VaultStorageManager.getVaultBytes(this);
        new AlertDialog.Builder(this)
                .setTitle("Clean temporary Vault files?")
                .setMessage("This only removes incomplete or temporary import files older than 24 hours. Valid source JARs and converted games in Game Vault are preserved, even when no profile uses them. Session saves and RMS data are never removed. Current Vault size: "
                        + formatSize(vaultBytes))
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clean", (dialog, which) -> importExecutor.execute(() -> {
                    long freed = com.trg.j2mehub.data.VaultStorageManager.cleanupUnusedJars(
                            getApplicationContext(), accountStore.getAll());
                    mainHandler.post(() -> {
                        refreshSessionCapacityCard();
                        Toast.makeText(this, "Freed " + formatSize(freed)
                                + " from unused Vault files.", Toast.LENGTH_LONG).show();
                    });
                }))
                .show();
    }

    private View buildEngineCard() {
        LinearLayout card = panel();
        card.addView(text("ENGINE STATUS", 11, GOLD, true));
        addTop(card, text(engineBridge.isAvailable() ? "ENGINE READY" : "ENGINE INTEGRATION PENDING",
                16, FG, true), 7);
        TextView detail = text(engineBridge.getStatusMessage(), 12, MUTED, false);
        detail.setLineSpacing(dp(3), 1f);
        addTop(card, detail, 5);
        return card;
    }

    private View buildSectionHeader() {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text("ACCOUNTS", 13, FG, true);
        titleRow.addView(heading, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button backup = compactAction("Import backup", PANEL_ALT, FG);
        backup.setOnClickListener(v -> openBackupImporter());
        titleRow.addView(backup, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        section.addView(titleRow);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText search = input("Search account, game or IGN");
        search.setText(profileSearchQuery);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence value, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable value) {
                profileSearchQuery = value == null ? "" : value.toString();
                visibleProfileCount = 20;
                refreshProfileCards();
            }
        });
        searchRow.addView(search, new LinearLayout.LayoutParams(0, dp(44), 1f));
        profileSortButton = compactAction(getString(R.string.profile_sort_button,
                profileSortMode.getShortLabel()), PANEL_ALT, FG);
        profileSortButton.setOnClickListener(v -> showProfileSortDialog());
        LinearLayout.LayoutParams sortParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        sortParams.leftMargin = dp(6);
        searchRow.addView(profileSortButton, sortParams);
        addTop(section, searchRow, 7);

        groupFilterButton = compactAction(activeGroupFilter.isEmpty()
                ? getString(R.string.group_filter_all) : activeGroupFilter, PANEL_ALT, FG);
        groupFilterButton.setOnClickListener(v -> showGroupFilterDialog());
        addTop(section, groupFilterButton, 6);
        return section;
    }

    private void showProfileSortDialog() {
        ProfileLibraryQuery.SortMode[] modes = ProfileLibraryQuery.SortMode.values();
        String[] labels = new String[modes.length];
        int selected = 0;
        for (int i = 0; i < modes.length; i++) {
            labels[i] = modes[i].getLabel();
            if (modes[i] == profileSortMode) selected = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Sort saved profiles")
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    profileSortMode = modes[which];
                    if (profileSortButton != null) {
                        profileSortButton.setText(getString(R.string.profile_sort_button, profileSortMode.getShortLabel()));
                    }
                    visibleProfileCount = 20;
                    refreshProfileCards();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private View buildSummary(int count) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(9), dp(8), dp(9));
        row.setBackground(roundRect(PANEL_ALT, dp(12)));
        profileCountView = text(String.valueOf(count), 17, Color.rgb(222, 190, 111), true);
        openTabsCountView = text("0", 17, FG, true);
        allocatedWorkersCountView = text("0", 17, Color.rgb(78, 190, 232), true);
        addSummaryMetric(row, "ACCOUNTS", profileCountView);
        addSummaryMetric(row, "OPEN TABS", openTabsCountView);
        addSummaryMetric(row, "RUNNING", allocatedWorkersCountView);
        return row;
    }

    private void addSummaryMetric(LinearLayout parent, String label, TextView value) {
        LinearLayout metric = new LinearLayout(this);
        metric.setOrientation(LinearLayout.VERTICAL);
        metric.setGravity(Gravity.CENTER);
        metric.addView(value);
        TextView caption = text(label, 8, MUTED, true);
        caption.setGravity(Gravity.CENTER);
        addTop(metric, caption, 2);
        parent.addView(metric, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private void updateLiveProfileSnapshot() {
        liveProfileIds = sessionProcessManager == null
                ? java.util.Collections.emptySet()
                : sessionProcessManager.getLiveProfileIds();
    }

    private void refreshCompactSummary(int accountCount) {
        if (profileCountView != null) profileCountView.setText(String.valueOf(accountCount));
        if (openTabsCountView != null) openTabsCountView.setText(String.valueOf(tabController.size()));
        if (allocatedWorkersCountView != null) {
            allocatedWorkersCountView.setText(String.valueOf(liveProfileIds.size()));
        }
    }

    private void updateDeleteSelectedButton() {
        if (deleteSelectedButton == null) return;
        int selected = selectedProfileIds.size();
        deleteSelectedButton.setText(selected == 0
                ? getString(R.string.delete_profiles)
                : getString(R.string.delete_profiles_count, selected));
        deleteSelectedButton.setVisibility(selected > 0 ? View.VISIBLE : View.GONE);
        deleteSelectedButton.setEnabled(selected > 0);
        deleteSelectedButton.setAlpha(1f);
    }

    private View buildEmptyState() {
        LinearLayout card = panel();
        card.addView(text("No accounts yet", 17, FG, true));
        TextView hint = text(
                "Import and convert each JAR in Game Vault, then choose the ready game when creating an account profile.",
                13, MUTED, false);
        hint.setLineSpacing(dp(4), 1f);
        addTop(card, hint, 7);
        Button add = button("Create first profile", PANEL_ALT, FG);
        add.setOnClickListener(v -> showAddProfileDialog());
        addTop(card, add, 14);
        return card;
    }

    private View buildProfileCard(AccountProfile profile, Set<Long> liveProfileIds) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(8), dp(10), dp(8));
        card.setBackground(roundRect(PANEL_ALT, dp(12)));

        boolean live = liveProfileIds != null && liveProfileIds.contains(profile.id);
        boolean paused = sessionControlStore.isPaused(profile.id);
        boolean openTab = tabController.isOpen(profile.id);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        CheckBox select = new CheckBox(this);
        select.setText("");
        select.setContentDescription("Select " + profile.displayName);
        select.setChecked(selectedProfileIds.contains(profile.id));
        select.setOnCheckedChangeListener((buttonView, checked) -> {
            if (checked) selectedProfileIds.add(profile.id);
            else selectedProfileIds.remove(profile.id);
            updateDeleteSelectedButton();
        });
        heading.addView(select, new LinearLayout.LayoutParams(dp(34), dp(38)));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = text(profile.displayName, 15, FG, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labels.addView(name);
        String subline = profile.gameTitle;
        if (!profile.inGameName.isEmpty()) subline += "  ·  " + profile.inGameName;
        if (profile.groupName != null && !profile.groupName.trim().isEmpty()) {
            subline += "  ·  " + profile.groupName.trim();
        }
        TextView details = text(subline, 10, MUTED, false);
        details.setSingleLine(true);
        details.setEllipsize(android.text.TextUtils.TruncateAt.END);
        addTop(labels, details, 2);
        labels.setOnClickListener(v -> showProfileActionsDialog(profile));
        labels.setOnLongClickListener(v -> {
            showProfileActionsDialog(profile);
            return true;
        });
        heading.addView(labels, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        int statusColor = live
                ? (paused ? GOLD : Color.rgb(116, 214, 157))
                : MUTED;
        TextView status = text(live ? (paused ? "PAUSED" : "RUNNING") : "STOPPED",
                9, statusColor, true);
        status.setPadding(dp(7), dp(5), dp(7), dp(5));
        status.setBackground(roundRect(PANEL, dp(12)));
        heading.addView(status);
        card.addView(heading);

        VaultGame vaultGame = null;
        if (profile.hasPrivateJarCopy()) {
            try {
                vaultGame = new GameVault(this).getGame(profile.jarAssetSha256);
            } catch (Exception ignored) { }
        }
        boolean gameReady = vaultGame != null && vaultGame.isSelectable();
        String openLabel = gameReady ? (live ? "Open" : "Launch")
                : (profile.hasPrivateJarCopy() ? "Prepare" : "Setup");
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);

        Button open = compactAction(openLabel, ACCENT, FG);
        open.setTextSize(11);
        open.setOnClickListener(v -> {
            if (gameReady || profile.hasPrivateJarCopy()) launchProfile(profile);
            else showVaultGamePicker(game -> selectVaultGameForProfile(profile.id, game));
        });
        addProfileAction(actions, open, 1.15f);

        Button pause = compactAction(paused ? "Resume" : "Pause", PANEL, FG);
        pause.setTextSize(11);
        pause.setEnabled(live);
        pause.setAlpha(live ? 1f : 0.48f);
        pause.setOnClickListener(v -> setSessionPaused(profile.id, !paused));
        addProfileAction(actions, pause, 1f);

        Button stop = compactAction(live || openTab ? "Stop" : "Stopped",
                live || openTab ? Color.rgb(73, 86, 105) : PANEL, FG);
        stop.setTextSize(11);
        stop.setEnabled(live || openTab);
        stop.setAlpha(live || openTab ? 1f : 0.48f);
        stop.setOnClickListener(v -> closeProfileSession(profile.id));
        addProfileAction(actions, stop, 0.9f);

        addTop(card, actions, 5);
        card.setOnLongClickListener(v -> {
            showProfileActionsDialog(profile);
            return true;
        });
        return card;
    }

    private Button compactAction(String label, int background, int foreground) {
        Button item = button(label, background, foreground);
        item.setTextSize(9);
        item.setMinWidth(0);
        item.setMinimumWidth(0);
        item.setPadding(dp(1), 0, dp(1), 0);
        item.setSingleLine(true);
        item.setMinHeight(dp(30));
        item.setMinimumHeight(dp(30));
        return item;
    }

    private void addProfileAction(LinearLayout parent, Button item, float weight) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(32), weight);
        params.setMargins(dp(2), 0, dp(2), 0);
        parent.addView(item, params);
    }

    private void showProxyInformation(AccountProfile profile) {
        String target = profile == null ? "Proxy settings" : "Proxy for " + profile.displayName;
        new AlertDialog.Builder(this)
                .setTitle(target)
                .setMessage("Proxy routing is not implemented in this J2ME Hub build yet. No proxy is being applied to this account.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void closeProfileSession(long profileId) {
        if (tabController.isOpen(profileId)) {
            closeProfileTab(profileId);
            refreshProfileCards();
            return;
        }
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profileId);
        long generation = lane == null ? 0L
                : sessionProcessManager.getGeneration(lane, profileId);
        sessionRecoveryStore.markStopped(profileId);
        sessionControlStore.clear(profileId);
        attachedSessionSurfaces.remove(profileId);
        resetSessionSurface(profileId);
        Intent close = new Intent(SessionSurfaceProtocol.ACTION_CLOSE_SESSION)
                .setPackage(getPackageName())
                .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation);
        sendBroadcast(close);
        refreshTabs();
        refreshProfileCards();
    }

    private void showProfileActionsDialog(AccountProfile profile) {
        if (profile == null) return;
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profile.id);
        boolean live = lane != null && sessionProcessManager.isProcessAlive(lane);
        boolean paused = sessionControlStore.isPaused(profile.id);
        boolean reminderScheduled =
                com.trg.j2mehub.runtime.ScheduledLaunchScheduler.isScheduled(this, profile.id);

        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        java.util.ArrayList<Runnable> actions = new java.util.ArrayList<>();
        labels.add("Change game from Vault");
        actions.add(() -> showVaultGamePicker(game ->
                selectVaultGameForProfile(profile.id, game)));
        labels.add("Edit group");
        actions.add(() -> showEditGroupDialog(profile));
        labels.add("Game settings");
        actions.add(() -> showProfileSettingsDialog(profile));
        if (live) {
            labels.add("Macros");
            actions.add(() -> showMacroDialog(profile));
        }
        labels.add("Export profile backup");
        actions.add(() -> openBackupExporter(profile));
        labels.add(reminderScheduled ? "Manage launch reminder" : "Schedule launch reminder");
        actions.add(() -> {
            if (reminderScheduled) showScheduledReminderDialog(profile);
            else showScheduleDialog(profile);
        });
        if (live) {
            labels.add(paused ? "Resume session" : "Pause session");
            actions.add(() -> setSessionPaused(profile.id, !paused));
            labels.add("Restart game session");
            actions.add(() -> confirmRestartSession(profile));
        }
        labels.add("Remove profile");
        actions.add(() -> confirmDelete(profile));

        new AlertDialog.Builder(this)
                .setTitle(profile.displayName)
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which >= 0 && which < actions.size()) actions.get(which).run();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void launchProfile(AccountProfile profile) {
        launchProfile(profile, true);
    }

    /**
     * Starts or reattaches exactly one selected session. Saved tabs are not
     * started during Hub cold start; the first explicit tab selection creates
     * its SurfaceView and queues its worker preparation.
     */
    private void launchProfile(AccountProfile profile, boolean activateTab) {
        if (profile == null) return;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            Toast.makeText(this, "Embedded game tabs require Android 11 or newer.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        long previousActiveId = tabController.getActiveProfileId();
        if (!tabController.isOpen(profile.id)) {
            tabController.open(profile.id, profile.displayName);
            if (!activateTab && previousActiveId > 0L) {
                tabController.select(previousActiveId);
            }
        }
        boolean pageAlreadyRefreshed = false;
        if (activateTab) {
            tabController.maximize(profile.id);
            if (selectedPage != PAGE_PROFILES) {
                showPage(PAGE_PROFILES);
                pageAlreadyRefreshed = true;
            }
        }
        persistTabState();
        if (!pageAlreadyRefreshed) refreshTabs();

        if (!profile.hasPrivateJarCopy()) {
            sessionRecoveryStore.markStopped(profile.id);
            Toast.makeText(this, "Select a converted game from Game Vault before launching this profile.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // The normal tab-switch path already has a live, attached worker.
        // Return before querying ActivityManager or reconciling all 32 process
        // slots; Android process checks are reserved for missing/unready surfaces.
        if (tabController.isOpen(profile.id)
                && attachedSessionSurfaces.contains(profile.id)
                && readySessionSurfaces.contains(profile.id)) {
            SessionLanePool.Lane attachedLane = sessionProcessManager.findAssignedLane(profile.id);
            if (attachedLane != null && sessionProcessManager.isProcessAlive(attachedLane)) {
                return;
            }
            // Android may kill a cached worker while the Hub still has stale
            // parent-side surface flags. Discard only this profile's stale view;
            // keep its recovery lease and account/RMS data so it can relaunch.
            attachedSessionSurfaces.remove(profile.id);
            readySessionSurfaces.remove(profile.id);
            pendingSurfaceProfiles.remove(profile.id);
            appliedSessionSettings.remove(profile.id);
            resetSessionSurface(profile.id);
        }

        boolean recoveryRequested = sessionRecoveryStore.shouldRecover(profile.id);
        SessionLanePool.Lane existingLane = sessionProcessManager.findAssignedLane(profile.id);
        // A running/recoverable profile already owns this worker lane. Reuse the
        // persisted lane without scanning ActivityManager's full process list.
        // Only check liveness for a lane whose recovery/keep-alive flag was cleared.
        boolean existingProcessAlive = existingLane != null && recoveryRequested;
        if (existingLane != null && !recoveryRequested) {
            existingProcessAlive = sessionProcessManager.isProcessAlive(existingLane);
        }
        if (SessionLeaseToken.shouldWaitForClosingWorker(
                existingLane == null ? 0L : profile.id,
                profile.id,
                existingProcessAlive,
                recoveryRequested)) {
            Toast.makeText(this, "This account is still closing its previous session. Try again shortly.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (existingLane != null && !existingProcessAlive) {
            attachedSessionSurfaces.remove(profile.id);
            sessionProcessManager.release(existingLane, profile.id);
            existingLane = null;
        }

        final SurfaceView profileSurface;
        try {
            profileSurface = getOrCreateSessionSurface(profile.id);
        } catch (Exception error) {
            Toast.makeText(this, "Unable to prepare the game surface: " + safeMessage(error),
                    Toast.LENGTH_LONG).show();
            return;
        }

        synchronized (launchesInProgress) {
            if (launchesInProgress.contains(profile.id)) return;
            if (!readySessionSurfaces.contains(profile.id)
                    || com.trg.j2mehub.runtime.SessionSurfaceCompat.getHostToken(profileSurface) == null) {
                if (pendingSurfaceProfiles.add(profile.id)) {
                    Toast.makeText(this, "Preparing the selected game surface...",
                            Toast.LENGTH_SHORT).show();
                }
                return;
            }
            pendingSurfaceProfiles.remove(profile.id);
            if (!launchesInProgress.add(profile.id)) return;
        }

        final boolean alreadyRunning = existingLane != null && recoveryRequested;
        final SessionLanePool.Lane lane;
        try {
            lane = existingLane != null && recoveryRequested
                    ? existingLane : sessionProcessManager.acquire(profile.id);
        } catch (Exception error) {
            synchronized (launchesInProgress) { launchesInProgress.remove(profile.id); }
            sessionRecoveryStore.markStopped(profile.id);
            Toast.makeText(this, safeMessage(error), Toast.LENGTH_LONG).show();
            return;
        }
        final long sessionGeneration = sessionProcessManager.getGeneration(lane, profile.id);

        final File sessionRoot;
        try {
            sessionRoot = SessionStorageLayout.ensureProfileRoot(getFilesDir(), profile.id);
        } catch (Exception error) {
            sessionRecoveryStore.markStopped(profile.id);
            sessionProcessManager.release(lane, profile.id);
            synchronized (launchesInProgress) { launchesInProgress.remove(profile.id); }
            Toast.makeText(this, "Session storage preparation failed: " + safeMessage(error),
                    Toast.LENGTH_LONG).show();
            return;
        }
        sessionRecoveryStore.markRunning(profile.id);
        sessionHealthStore.markStarted(profile.id);
        Toast.makeText(this, "Preparing " + profile.displayName + " in " + lane.name() + " lane...",
                Toast.LENGTH_SHORT).show();

        importExecutor.execute(() -> {
            try {
                GameVault vault = new GameVault(getApplicationContext());
                GameAsset legacyAsset = new GameAsset(profile.jarAssetSha256,
                        profile.jarFilePath, profile.jarFileName, profile.jarSizeBytes);
                VaultGame vaultGame = prepareVaultGame(vault, legacyAsset, profile.gameTitle);
                HubEngineInstaller.InstalledGame game = HubEngineInstaller.installVaultGame(
                        (Application) getApplication(), sessionRoot,
                        vault.getPreparedGameRoot(vaultGame.asset.sha256), vaultGame);

                mainHandler.post(() -> {
                    refreshGameVaultCard();
                    try {
                        if (isFinishing() || isDestroyed()
                                || !tabController.isOpen(profile.id)
                                || !sessionRecoveryStore.shouldRecover(profile.id)) {
                            if (!alreadyRunning) sessionProcessManager.release(lane, profile.id);
                            sessionRecoveryStore.markStopped(profile.id);
                            return;
                        }

                        Intent intent = new Intent(Intent.ACTION_DEFAULT,
                                Uri.parse(game.appDirectory));
                        intent.setClassName(MainActivity.this, lane.getWorkerActivityClassName());
                        intent.putExtra("midletName", game.title);
                        intent.putExtra(SessionProcessManager.EXTRA_PROFILE_ID, profile.id);
                        intent.putExtra(SessionProcessManager.EXTRA_PROFILE_NAME, profile.displayName);
                        intent.putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, sessionGeneration);
                        intent.putExtra(SessionProcessManager.EXTRA_SESSION_ROOT, game.sessionRoot);
                        intent.putExtra("com.trg.j2mehub.GAME_SHA256", profile.jarAssetSha256);
                        ProfileSettings profileSettings = ProfileSettings.decode(profile.settingsJson);
                        boolean foreground = tabController.isMaximized(profile.id)
                                && tabController.getActiveProfileId() == profile.id;
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_TARGET_FPS,
                                com.trg.j2mehub.runtime.SessionRenderPolicy.effectiveTargetFps(
                                        profileSettings.targetFps, foreground));
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_BACKGROUND, !foreground);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_SETTINGS_REVISION,
                                android.os.SystemClock.elapsedRealtimeNanos());
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_RENDER_SCALE, profileSettings.renderScale);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_KEEP_SCREEN_ON,
                                foreground && profileSettings.keepScreenOn);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_BUTTON_OPACITY, profileSettings.buttonOpacity);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_ORIENTATION, profileSettings.orientation);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_KEYMAP, profileSettings.keymap);
                        intent.putExtra(SessionProcessManager.EXTRA_KEEP_ALIVE, true);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profile.id);
                        Bundle surfaceData = new Bundle();
                        surfaceData.putBinder(SessionSurfaceProtocol.EXTRA_HOST_TOKEN,
                                com.trg.j2mehub.runtime.SessionSurfaceCompat.getHostToken(profileSurface));
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_SURFACE_DATA, surfaceData);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_CALLBACK, surfaceMessenger);
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_WIDTH, profileSurface.getWidth());
                        intent.putExtra(SessionSurfaceProtocol.EXTRA_HEIGHT, profileSurface.getHeight());
                        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                        startActivity(intent);
                    } catch (Exception error) {
                        if (!alreadyRunning && !sessionProcessManager.isProcessAlive(lane)) {
                            sessionProcessManager.release(lane, profile.id);
                            sessionRecoveryStore.markStopped(profile.id);
                        }
                        Toast.makeText(MainActivity.this,
                                "Unable to start this session: " + safeMessage(error),
                                Toast.LENGTH_LONG).show();
                    } finally {
                        synchronized (launchesInProgress) {
                            launchesInProgress.remove(profile.id);
                        }
                    }
                });
            } catch (Exception error) {
                if (!alreadyRunning && !sessionProcessManager.isProcessAlive(lane)) {
                    sessionProcessManager.release(lane, profile.id);
                    sessionRecoveryStore.markStopped(profile.id);
                }
                mainHandler.post(() -> {
                    synchronized (launchesInProgress) {
                        launchesInProgress.remove(profile.id);
                    }
                    if (!isFinishing()) {
                        Toast.makeText(this, "Game preparation failed: " + safeMessage(error),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void resumeSelectedSession() {
        long selectedId = tabController.getActiveProfileId();
        if (selectedId <= 0L) {
            Toast.makeText(this, "Open a game tab first.", Toast.LENGTH_SHORT).show();
            return;
        }
        AccountProfile profile = findProfile(selectedId);
        if (profile == null) {
            closeProfileTab(selectedId);
            return;
        }
        launchProfile(profile, true);
    }

    private void minimizeActiveTab() {
        if (!tabController.isMaximized()) return;
        tabController.minimize();
        persistTabState();
        applyActiveSurface();
        applyGamePresentation();
    }

    private void restoreTabState() {
        android.content.SharedPreferences prefs =
                getSharedPreferences(TAB_PREFS, MODE_PRIVATE);
        String encoded = prefs.getString(TAB_LIST_KEY, "[]");
        try {
            JSONArray items = new JSONArray(encoded);
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                long profileId = item.optLong("profileId", 0L);
                AccountProfile profile = findProfile(profileId);
                if (profile != null) tabController.open(profile.id, profile.displayName);
            }
            long active = prefs.getLong(ACTIVE_TAB_KEY, 0L);
            if (active > 0L) tabController.select(active);
        } catch (Exception ignored) {
            tabController.closeAll();
        }
    }

    private void persistTabState() {
        JSONArray items = new JSONArray();
        for (GameTab tab : tabController.getTabs()) {
            JSONObject item = new JSONObject();
            try {
                item.put("profileId", tab.getProfileId());
                item.put("title", tab.getTitle());
                items.put(item);
            } catch (Exception ignored) {
                // Keep other tab records if one title cannot be serialized.
            }
        }
        getSharedPreferences(TAB_PREFS, MODE_PRIVATE).edit()
                .putString(TAB_LIST_KEY, items.toString())
                .putLong(ACTIVE_TAB_KEY, tabController.getActiveProfileId())
                .apply();
    }

    private void refreshTabs() {
        if (tabStrip == null) return;
        List<GameTab> tabs = tabController.getTabs();
        tabStrip.setTabs(tabs, tabController.getActiveProfileId());
        // Apply worker render transitions before changing dock visibility, because
        // hiding the active SurfaceView can synchronously destroy its display surface.
        applyActiveSurface();
        applyGamePresentation();
        refreshTabCounters();
    }

    private void refreshTabCounters() {
        if (openTabsCountView != null) {
            openTabsCountView.setText(String.valueOf(tabController.size()));
        }
        // Use the most recent one-snapshot worker inventory; never scan once per card.
        if (allocatedWorkersCountView != null) {
            allocatedWorkersCountView.setText(String.valueOf(liveProfileIds.size()));
        }
    }

    private void refreshProfileCards() {
        if (profileCardsContainer == null || accountStore == null) return;
        List<AccountProfile> allProfiles = accountStore.getAll();
        updateLiveProfileSnapshot();
        profileCache.clear();
        for (AccountProfile profile : allProfiles) profileCache.put(profile.id, profile);
        profileCacheInitialized = true;
        java.util.HashSet<Long> existingIds = new java.util.HashSet<>();
        for (AccountProfile profile : allProfiles) existingIds.add(profile.id);
        selectedProfileIds.retainAll(existingIds);
        refreshCompactSummary(allProfiles.size());
        updateDeleteSelectedButton();
        if (homeProfilesValue != null) homeProfilesValue.setText(String.valueOf(allProfiles.size()));
        profileCardsContainer.removeAllViews();

        List<AccountProfile> profiles = ProfileLibraryQuery.filterAndSort(
                allProfiles, profileSearchQuery, activeGroupFilter, profileSortMode);
        if (profiles.isEmpty()) {
            boolean noSavedProfiles = allProfiles.isEmpty();
            boolean noFilters = profileSearchQuery.trim().isEmpty() && activeGroupFilter.isEmpty();
            if (noSavedProfiles && noFilters) {
                addTop(profileCardsContainer, buildEmptyState(), 0);
            } else {
                String emptyMessage = noSavedProfiles
                        ? "No accounts yet."
                        : "No profiles match the current search or group filter.";
                addTop(profileCardsContainer, text(emptyMessage, 13, MUTED, false), 4);
            }
        } else {
            final int filteredProfileCount = profiles.size();
            int shown = Math.min(visibleProfileCount, filteredProfileCount);
            for (int i = 0; i < shown; i++) {
                addTop(profileCardsContainer, buildProfileCard(profiles.get(i), liveProfileIds), 10);
            }
            if (shown < filteredProfileCount) {
                Button more = button("Load 20 more profiles (" + (filteredProfileCount - shown)
                        + " remaining)", PANEL_ALT, FG);
                more.setOnClickListener(v -> {
                    visibleProfileCount = Math.min(filteredProfileCount, visibleProfileCount + 20);
                    refreshProfileCards();
                });
                addTop(profileCardsContainer, more, 12);
            } else if (visibleProfileCount > 20) {
                Button collapse = button("Show first 20 profiles", PANEL_ALT, FG);
                collapse.setOnClickListener(v -> {
                    visibleProfileCount = 20;
                    refreshProfileCards();
                });
                addTop(profileCardsContainer, collapse, 12);
            }
        }
    }

    private AccountProfile findProfile(long profileId) {
        if (accountStore == null || profileId <= 0L) return null;
        if (!profileCacheInitialized) {
            profileCache.clear();
            for (AccountProfile profile : accountStore.getAll()) {
                profileCache.put(profile.id, profile);
            }
            profileCacheInitialized = true;
        }
        return profileCache.get(profileId);
    }

    private void invalidateProfileCache() {
        profileCache.clear();
        profileCacheInitialized = false;
    }

    private void openProfileTab(AccountProfile profile) {
        tabController.open(profile.id, profile.displayName);
        persistTabState();
        refreshTabs();
    }

    private void selectProfileTab(long profileId) {
        AccountProfile profile = findProfile(profileId);
        if (profile == null) {
            closeProfileTab(profileId);
            return;
        }
        // launchProfile() owns selection, persistence and exactly one tab refresh.
        // Avoid the former duplicate showPage()+refreshTabs()+launchProfile refresh.
        launchProfile(profile, true);
    }

    private void closeProfileTab(long profileId) {
        if (!tabController.close(profileId)) return;
        persistTabState();

        attachedSessionSurfaces.remove(profileId);
        readySessionSurfaces.remove(profileId);
        pendingSurfaceProfiles.remove(profileId);
        appliedSessionSettings.remove(profileId);
        if (effectiveForegroundProfileId == profileId) effectiveForegroundProfileId = 0L;
        sessionRecoveryStore.markStopped(profileId);
        sessionControlStore.clear(profileId);
        com.trg.j2mehub.runtime.MacroStore.abortRecording(this, profileId);
        resetSessionSurface(profileId);

        SessionLanePool.Lane lane = sessionProcessManager.findLane(profileId);
        long generation = lane == null ? 0L
                : sessionProcessManager.getGeneration(lane, profileId);
        Intent close = new Intent(SessionSurfaceProtocol.ACTION_CLOSE_SESSION)
                .setPackage(getPackageName())
                .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation);
        sendBroadcast(close);

        refreshTabs();
    }

    private SurfaceView getOrCreateSessionSurface(long profileId) {
        SurfaceView existing = sessionSurfaces.get(profileId);
        if (existing != null) return existing;
        if (sessionSurfaceFrame == null) throw new IllegalStateException("Hub surface is not ready.");

        SurfaceView view = new SurfaceView(this);
        // The embedded SurfaceControlViewHost hierarchy needs the SurfaceView
        // above its parent window to receive input events.
        view.setZOrderOnTop(true);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        view.setVisibility(tabController.isMaximized(profileId)
                && tabController.getActiveProfileId() == profileId ? View.VISIBLE : View.INVISIBLE);
        sessionSurfaces.put(profileId, view);
        view.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                applyActiveSurface();
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                if (width > 0 && height > 0) {
                    readySessionSurfaces.add(profileId);
                    notifySessionResize(profileId, width, height);
                    boolean shouldStart;
                    synchronized (launchesInProgress) {
                        shouldStart = pendingSurfaceProfiles.remove(profileId);
                    }
                    if (shouldStart && tabController.isMaximized(profileId)
                            && !attachedSessionSurfaces.contains(profileId)) {
                        AccountProfile profile = findProfile(profileId);
                        if (profile != null) launchProfile(profile, false);
                    }
                }
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                readySessionSurfaces.remove(profileId);
                attachedSessionSurfaces.remove(profileId);
            }
        });
        sessionSurfaceFrame.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return view;
    }

    private void resetSessionSurface(long profileId) {
        SurfaceView old = sessionSurfaces.remove(profileId);
        readySessionSurfaces.remove(profileId);
        appliedSessionSettings.remove(profileId);
        if (visibleSurfaceProfileId == profileId) visibleSurfaceProfileId = 0L;
        if (old != null && sessionSurfaceFrame != null) {
            // Detaching this SurfaceView removes its child surface from the Hub
            // hierarchy on API 30-35, where clearChildSurfacePackage is not public.
            sessionSurfaceFrame.removeView(old);
        }
    }

    private void notifySessionResize(long profileId, int width, int height) {
        if (!attachedSessionSurfaces.contains(profileId) || width <= 0 || height <= 0) return;
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profileId);
        if (lane == null) return;
        long generation = sessionProcessManager.getGeneration(lane, profileId);
        if (generation <= 0L) return;
        Intent resize = new Intent(SessionSurfaceProtocol.ACTION_RESIZE_SESSION)
                .setPackage(getPackageName())
                .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation)
                .putExtra(SessionSurfaceProtocol.EXTRA_WIDTH, width)
                .putExtra(SessionSurfaceProtocol.EXTRA_HEIGHT, height);
        sendBroadcast(resize);
    }

    private void applyGamePresentation() {
        if (sessionDock == null) return;
        boolean hasTabs = tabController.size() > 0;
        boolean maximized = tabController.isMaximized();
        // The account manager hides the complete game dock. Only one full-size
        // game SurfaceView is visible, avoiding a full-screen graphics buffer per
        // background tab on low-memory devices.
        sessionDock.setVisibility(maximized && hasTabs ? View.VISIBLE : View.GONE);
        if (headerBar != null) headerBar.setVisibility(maximized ? View.GONE : View.VISIBLE);
        if (pageContainer != null) pageContainer.setVisibility(maximized ? View.GONE : View.VISIBLE);
        if (bottomNavigation != null) {
            bottomNavigation.setVisibility(maximized ? View.GONE : View.VISIBLE);
        }
        if (accountActionBar != null) {
            accountActionBar.setVisibility(!maximized && selectedPage == PAGE_PROFILES
                    ? View.VISIBLE : View.GONE);
        }
        if (pageBackButton != null) {
            pageBackButton.setVisibility(!maximized && selectedPage != PAGE_PROFILES
                    ? View.VISIBLE : View.GONE);
        }
        if (sessionModeButton != null) {
            sessionModeButton.setText(R.string.session_mode_accounts);
            sessionModeButton.setContentDescription("Return to accounts; keep this game running");
        }

        ViewGroup.LayoutParams dockRaw = sessionDock.getLayoutParams();
        if (dockRaw instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams dockParams = (LinearLayout.LayoutParams) dockRaw;
            dockParams.height = maximized ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT;
            dockParams.weight = maximized ? 1f : 0f;
            dockParams.bottomMargin = maximized ? 0 : dp(6);
            sessionDock.setLayoutParams(dockParams);
        }
        if (sessionSurfaceFrame != null) {
            sessionSurfaceFrame.setVisibility(maximized ? View.VISIBLE : View.GONE);
            ViewGroup.LayoutParams surfaceRaw = sessionSurfaceFrame.getLayoutParams();
            if (surfaceRaw instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams surfaceParams = (LinearLayout.LayoutParams) surfaceRaw;
                surfaceParams.height = 0;
                surfaceParams.weight = maximized ? 1f : 0f;
                surfaceParams.topMargin = maximized ? dp(3) : 0;
                sessionSurfaceFrame.setLayoutParams(surfaceParams);
            }
        }
    }

    private void applyActiveSurface() {
        if (sessionSurfaceFrame == null) return;
        long activeId = tabController.getActiveProfileId();
        boolean maximized = tabController.isMaximized();
        long nextForegroundProfileId = maximized ? activeId : 0L;

        // Apply render budgets before hiding/detaching the previous SurfaceView.
        // SurfaceHolder.surfaceDestroyed() may fire synchronously from visibility
        // changes, so the previous worker must receive its 15 FPS cap first.
        long previousForegroundProfileId = effectiveForegroundProfileId;
        if (nextForegroundProfileId != previousForegroundProfileId) {
            effectiveForegroundProfileId = nextForegroundProfileId;
            if (previousForegroundProfileId > 0L
                    && previousForegroundProfileId != nextForegroundProfileId) {
                dispatchEffectiveProfileSettings(previousForegroundProfileId, false);
            }
            if (nextForegroundProfileId > 0L) {
                dispatchEffectiveProfileSettings(nextForegroundProfileId, true);
            }
        }

        // Only the old and new selected surfaces need a visibility update.
        // Avoid walking every previously opened tab on the UI thread.
        if (visibleSurfaceProfileId != nextForegroundProfileId) {
            long previousSurfaceId = visibleSurfaceProfileId;
            SurfaceView previousSurface = sessionSurfaces.get(previousSurfaceId);
            if (previousSurface != null
                    && previousSurface.getVisibility() != View.INVISIBLE) {
                attachedSessionSurfaces.remove(previousSurfaceId);
                readySessionSurfaces.remove(previousSurfaceId);
                appliedSessionSettings.remove(previousSurfaceId);
                previousSurface.setVisibility(View.INVISIBLE);
            }
            visibleSurfaceProfileId = nextForegroundProfileId;
        }

        if (nextForegroundProfileId > 0L) {
            SurfaceView activeSurface = sessionSurfaces.get(nextForegroundProfileId);
            if (activeSurface != null) {
                if (activeSurface.getVisibility() != View.VISIBLE) {
                    activeSurface.setVisibility(View.VISIBLE);
                }
                if (!activeSurface.isFocused()) activeSurface.requestFocus();
            }
        }
    }

        private void dispatchEffectiveProfileSettings(long profileId, boolean foreground) {
        AccountProfile profile = findProfile(profileId);
        if (profile == null) {
            appliedSessionSettings.remove(profileId);
            return;
        }

        // Compute a monotonically increasing revision even when the worker's
        // display SurfaceView is currently detached. The next launch/reattach
        // carries this revision so an older delayed background command cannot
        // release the newly attached foreground host.
        SessionLanePool.Lane lane = sessionProcessManager.findAssignedLane(profileId);
        long generation = lane == null ? 0L
                : sessionProcessManager.getGeneration(lane, profileId);
        String stateKey = com.trg.j2mehub.runtime.SessionRenderPolicy.stateKey(
                generation, profile.settingsJson, foreground);
        if (!com.trg.j2mehub.runtime.SessionRenderPolicy.shouldDispatch(
                appliedSessionSettings.get(profileId), stateKey)) {
            return;
        }

        // Device elapsed-realtime is monotonic across Hub process restarts,
        // so a delayed background command from an older Hub instance can never
        // detach a newly reattached foreground surface.
        long revision = android.os.SystemClock.elapsedRealtimeNanos();
        appliedSessionSettings.put(profileId, stateKey);

        // The worker's SURFACE_READY callback itself proves its remote host
        // is attached. Do not require the local SurfaceHolder ready flag here:
        // a tab may have been hidden while that callback was in flight, and the
        // background command must still release the late-attached remote host.
        if (lane == null || !attachedSessionSurfaces.contains(profileId)) {
            return;
        }

        ProfileSettings settings = ProfileSettings.decode(profile.settingsJson);
        int fps = com.trg.j2mehub.runtime.SessionRenderPolicy.effectiveTargetFps(
                settings.targetFps, foreground);
        Intent update = new Intent(SessionSurfaceProtocol.ACTION_APPLY_SETTINGS)
                .setPackage(getPackageName())
                .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation)
                .putExtra(SessionSurfaceProtocol.EXTRA_SETTINGS_REVISION, revision)
                .putExtra(SessionSurfaceProtocol.EXTRA_BACKGROUND, !foreground)
                .putExtra(SessionSurfaceProtocol.EXTRA_TARGET_FPS, fps)
                .putExtra(SessionSurfaceProtocol.EXTRA_RENDER_SCALE, settings.renderScale)
                .putExtra(SessionSurfaceProtocol.EXTRA_KEEP_SCREEN_ON,
                        foreground && settings.keepScreenOn)
                .putExtra(SessionSurfaceProtocol.EXTRA_BUTTON_OPACITY, settings.buttonOpacity)
                .putExtra(SessionSurfaceProtocol.EXTRA_ORIENTATION, settings.orientation)
                .putExtra(SessionSurfaceProtocol.EXTRA_KEYMAP, settings.keymap);
        sendBroadcast(update);
    }

        private boolean handleSurfaceMessage(Message message) {
        if (message == null) return false;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return true;
        Bundle data = message.getData();
        long profileId = data.getLong(SessionSurfaceProtocol.EXTRA_PROFILE_ID, 0L);
        if (profileId <= 0L) return true;

        if (message.what == SessionSurfaceProtocol.MSG_SURFACE_FAILED) {
            Toast.makeText(this, "Unable to attach game surface: "
                    + data.getString("error", "Unknown surface error"),
                    Toast.LENGTH_LONG).show();
            return true;
        }
        if (message.what != SessionSurfaceProtocol.MSG_SURFACE_READY) return false;

        Object nextPackage = com.trg.j2mehub.runtime.SessionSurfaceCompat.readSurfacePackage(data);
        SurfaceView targetSurface = sessionSurfaces.get(profileId);
        if (nextPackage == null || targetSurface == null) {
            if (nextPackage != null) com.trg.j2mehub.runtime.SessionSurfaceCompat.release(nextPackage);
            Intent close = new Intent(SessionSurfaceProtocol.ACTION_CLOSE_SESSION)
                    .setPackage(getPackageName())
                    .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId);
            sendBroadcast(close);
            return true;
        }
        com.trg.j2mehub.runtime.SessionSurfaceCompat.mount(targetSurface, nextPackage);
        sessionRecoveryStore.markRunning(profileId);
        sessionHealthStore.markReady(profileId);
        if (sessionHealthStore.needsRecoveryAcknowledgement(profileId)) {
            sessionHealthStore.markRecovered(profileId);
        }
        attachedSessionSurfaces.add(profileId);
        updateLiveProfileSnapshot();
        refreshTabCounters();
        if (sessionControlStore.isPaused(profileId)) {
            setSessionPaused(profileId, true);
        }
        boolean foreground = tabController.isMaximized(profileId)
                && profileId == tabController.getActiveProfileId();
        // A worker can finish attaching after the user has already switched tabs
        // or minimized. Apply its current mode either way: background mode lowers
        // Canvas FPS and releases this just-created display host; foreground mode
        // restores the selected tab's saved FPS and keeps its host mounted.
        appliedSessionSettings.remove(profileId);
        dispatchEffectiveProfileSettings(profileId, foreground);
        if (foreground) applyActiveSurface();

        return true;
    }

    private String safeMessage(Throwable error) {
        String message = error == null ? null : error.getMessage();
        return message == null || message.trim().isEmpty()
                ? "Unknown error" : message;
    }

    private void showAddProfileDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText account = input("Account label (e.g. Account 01)");
        EditText ign = input("In-game name (optional)");
        EditText group = input("Group (optional, e.g. Main / Farm)");
        final VaultGame[] selectedGame = new VaultGame[1];
        Button chooseGame = button("Choose game from Game Vault", PANEL_ALT, FG);
        chooseGame.setOnClickListener(v -> showVaultGamePicker(game -> {
            selectedGame[0] = game;
            chooseGame.setText(getString(R.string.profile_selected_game, game.title));
        }));
        form.addView(account);
        addTop(form, chooseGame, 10);
        addTop(form, ign, 10);
        addTop(form, group, 10);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("New account profile")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save profile", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String label = AccountProfileRules.normalize(account.getText().toString());
                    if (label.isEmpty()) {
                        account.setError("Account label is required");
                        return;
                    }
                    if (selectedGame[0] == null || !selectedGame[0].isSelectable()) {
                        Toast.makeText(this, "Choose a converted game from Game Vault first.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    long profileId = accountStore.add(label, selectedGame[0].title,
                            ign.getText().toString(), group.getText().toString());
                    int updated = accountStore.setGameAsset(profileId,
                            selectedGame[0].title, selectedGame[0].asset);
                    if (updated <= 0) {
                        accountStore.delete(profileId);
                        Toast.makeText(this, "Unable to assign the selected Vault game.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    dialog.dismiss();
                    refreshProfileCards();
                    refreshGameVaultCard();
                }));
        dialog.show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_POST_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            Toast.makeText(this, granted
                    ? "Notifications enabled. Scheduled reminders will be shown."
                    : "Notifications denied. Reminders remain scheduled but will not be visible.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showMacroDialog(AccountProfile profile) {
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profile.id);
        boolean live = lane != null && sessionProcessManager.isProcessAlive(lane);
        boolean recording = com.trg.j2mehub.runtime.MacroStore.isRecording(this, profile.id);
        String[] actions = live
                ? (recording
                    ? new String[]{"Stop recording and save", "Play saved macro", "Stop playback", "Delete saved macro"}
                    : new String[]{"Record new macro", "Play saved macro", "Stop playback", "Delete saved macro"})
                : new String[]{"Play saved macro", "Delete saved macro"};
        new AlertDialog.Builder(this)
                .setTitle("Macros · " + profile.displayName)
                .setItems(actions, (dialog, which) -> {
                    String action = actions[which];
                    if (action.startsWith("Record")) promptMacroName(profile);
                    else if (action.startsWith("Stop recording")) stopMacroRecording(profile);
                    else if (action.equals("Stop playback")) {
                        sendMacroCommand(profile.id,
                                com.trg.j2mehub.runtime.SessionMacroProtocol.ACTION_STOP_PLAYBACK, null);
                    } else if (action.startsWith("Play")) chooseMacro(profile, false);
                    else chooseMacro(profile, true);
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void promptMacroName(AccountProfile profile) {
        EditText name = input("Macro name");
        new AlertDialog.Builder(this)
                .setTitle("Record key sequence")
                .setView(name)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Start recording", (dialog, which) -> {
                    try {
                        String value = name.getText().toString();
                        com.trg.j2mehub.runtime.MacroStore.startRecording(this, profile.id, value);
                        sendMacroCommand(profile.id,
                                com.trg.j2mehub.runtime.SessionMacroProtocol.ACTION_START_RECORD, null);
                        Toast.makeText(this, "Recording started. Play the game normally, then stop recording.",
                                Toast.LENGTH_LONG).show();
                    } catch (Exception error) {
                        Toast.makeText(this, safeMessage(error), Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }

    private void stopMacroRecording(AccountProfile profile) {
        sendMacroCommand(profile.id,
                com.trg.j2mehub.runtime.SessionMacroProtocol.ACTION_STOP_RECORD, null);
        mainHandler.postDelayed(() -> {
            com.trg.j2mehub.runtime.MacroSequence sequence =
                    com.trg.j2mehub.runtime.MacroStore.finishRecording(this, profile.id);
            Toast.makeText(this, sequence.size() + " key events saved in this profile's macro library.",
                    Toast.LENGTH_LONG).show();
        }, 250L);
    }

    private void chooseMacro(AccountProfile profile, boolean delete) {
        List<String> names = com.trg.j2mehub.runtime.MacroStore.getMacroNames(this, profile.id);
        if (names.isEmpty()) {
            Toast.makeText(this, "No saved macros for this profile.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] options = names.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle(delete ? "Delete macro" : "Play macro")
                .setItems(options, (dialog, which) -> {
                    String name = options[which];
                    if (delete) {
                        com.trg.j2mehub.runtime.MacroStore.delete(this, profile.id, name);
                        Toast.makeText(this, "Macro deleted.", Toast.LENGTH_SHORT).show();
                    } else {
                        com.trg.j2mehub.runtime.MacroSequence macro =
                                com.trg.j2mehub.runtime.MacroStore.load(this, profile.id, name);
                        if (macro.size() == 0) {
                            Toast.makeText(this, "This macro has no recorded key events.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        sendMacroCommand(profile.id,
                                com.trg.j2mehub.runtime.SessionMacroProtocol.ACTION_PLAY,
                                macro.encode());
                        Toast.makeText(this, "Playing " + name + ".", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendMacroCommand(long profileId, String action, String sequence) {
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profileId);
        if (lane == null || !sessionProcessManager.isProcessAlive(lane)) {
            Toast.makeText(this, "This profile has no live game session.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        long generation = sessionProcessManager.getGeneration(lane, profileId);
        Intent command = new Intent(action)
                .setPackage(getPackageName())
                .putExtra(com.trg.j2mehub.runtime.SessionMacroProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra(com.trg.j2mehub.runtime.SessionMacroProtocol.EXTRA_GENERATION, generation);
        if (sequence != null) {
            command.putExtra(com.trg.j2mehub.runtime.SessionMacroProtocol.EXTRA_SEQUENCE, sequence);
        }
        sendBroadcast(command);
    }

    private void showScheduleDialog(AccountProfile profile) {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            calendar.set(java.util.Calendar.YEAR, year);
            calendar.set(java.util.Calendar.MONTH, month);
            calendar.set(java.util.Calendar.DAY_OF_MONTH, day);
            new TimePickerDialog(this, (timeView, hour, minute) -> {
                calendar.set(java.util.Calendar.HOUR_OF_DAY, hour);
                calendar.set(java.util.Calendar.MINUTE, minute);
                calendar.set(java.util.Calendar.SECOND, 0);
                calendar.set(java.util.Calendar.MILLISECOND, 0);
                long when = calendar.getTimeInMillis();
                try {
                    com.trg.j2mehub.runtime.ScheduledLaunchScheduler.schedule(
                            this, profile.id, profile.displayName, when);
                    boolean notificationsEnabled =
                            androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled();
                    if (!notificationsEnabled && Build.VERSION.SDK_INT >= 33
                            && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                                REQUEST_POST_NOTIFICATIONS);
                    } else if (!notificationsEnabled) {
                        Toast.makeText(this,
                                "Reminder scheduled. Enable notifications in Android Settings to see it.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Launch reminder scheduled.",
                                Toast.LENGTH_LONG).show();
                    }
                    refreshProfileCards();
                } catch (Exception error) {
                    Toast.makeText(this, "Unable to schedule: " + safeMessage(error),
                            Toast.LENGTH_LONG).show();
                }
            }, calendar.get(java.util.Calendar.HOUR_OF_DAY),
                    calendar.get(java.util.Calendar.MINUTE),
                    android.text.format.DateFormat.is24HourFormat(this)).show();
        }, calendar.get(java.util.Calendar.YEAR),
                calendar.get(java.util.Calendar.MONTH),
                calendar.get(java.util.Calendar.DAY_OF_MONTH)).show();
    }

    private void showScheduledReminderDialog(AccountProfile profile) {
        new AlertDialog.Builder(this)
                .setTitle("Scheduled reminder")
                .setItems(new String[]{"Cancel reminder", "Reschedule reminder"}, (dialog, which) -> {
                    if (which == 0) {
                        com.trg.j2mehub.runtime.ScheduledLaunchScheduler.cancel(this, profile.id);
                        refreshProfileCards();
                        Toast.makeText(this, "Scheduled reminder cancelled.", Toast.LENGTH_SHORT).show();
                    } else {
                        com.trg.j2mehub.runtime.ScheduledLaunchScheduler.cancel(this, profile.id);
                        showScheduleDialog(profile);
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void handleScheduledLaunch(Intent intent) {
        if (intent == null) return;
        long profileId = intent.getLongExtra("com.trg.j2mehub.SCHEDULED_PROFILE_ID", 0L);
        if (profileId <= 0L) return;
        Intent consumed = new Intent(intent);
        consumed.removeExtra("com.trg.j2mehub.SCHEDULED_PROFILE_ID");
        setIntent(consumed);
        AccountProfile profile = findProfile(profileId);
        if (profile != null) {
            mainHandler.postDelayed(() -> launchProfile(profile), 300L);
        } else {
            Toast.makeText(this, "The scheduled profile no longer exists.",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleScheduledLaunch(intent);
    }

    private void openDiagnosticsExporter() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, "j2me-hub-diagnostics.txt");
        try {
            startActivityForResult(intent, REQUEST_EXPORT_DIAGNOSTICS);
        } catch (Exception error) {
            Toast.makeText(this, "No document provider is available for diagnostics export.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openBackupExporter(AccountProfile profile) {
        if (profile == null || !profile.hasPrivateJarCopy()) {
            Toast.makeText(this, "Attach a private JAR before exporting a backup.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        backupTargetProfileId = profile.id;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE,
                profile.displayName.replaceAll("[^A-Za-z0-9._-]", "_") + ".j2mehub.zip");
        try {
            startActivityForResult(intent, REQUEST_EXPORT_PROFILE);
        } catch (Exception error) {
            Toast.makeText(this, "No document provider is available for backup export.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openBackupImporter() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_IMPORT_BACKUP);
        } catch (Exception error) {
            Toast.makeText(this, "No document provider is available for backup import.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showGroupFilterDialog() {
        java.util.LinkedHashSet<String> groups = new java.util.LinkedHashSet<>();
        for (AccountProfile profile : accountStore.getAll()) {
            if (profile.groupName != null && !profile.groupName.trim().isEmpty()) {
                groups.add(profile.groupName.trim());
            }
        }
        java.util.ArrayList<String> values = new java.util.ArrayList<>();
        values.add("All profiles");
        values.addAll(groups);
        String[] labels = values.toArray(new String[0]);
        int selected = activeGroupFilter.isEmpty() ? 0 : Math.max(0, values.indexOf(activeGroupFilter));
        new AlertDialog.Builder(this)
                .setTitle("Filter account groups")
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    activeGroupFilter = which == 0 ? "" : values.get(which);
                    if (groupFilterButton != null) {
                        groupFilterButton.setText(activeGroupFilter.isEmpty()
                                ? "All groups" : activeGroupFilter);
                    }
                    visibleProfileCount = 20;
                    refreshProfileCards();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditGroupDialog(AccountProfile profile) {
        EditText group = input("Group name (blank removes group)");
        group.setText(profile.groupName);
        new AlertDialog.Builder(this)
                .setTitle("Set account group")
                .setView(group)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    accountStore.setGroupName(profile.id, group.getText().toString());
                    refreshProfileCards();
                })
                .show();
    }

    private void showProfileSettingsDialog(AccountProfile profile) {
        ProfileSettings current = ProfileSettings.decode(profile.settingsJson);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(6), dp(18), 0);
        EditText fps = input("Target FPS (0 = engine default)");
        fps.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        fps.setText(String.valueOf(current.targetFps));
        EditText scale = input("Render scale (0.50 to 1.00)");
        scale.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        scale.setText(String.valueOf(current.renderScale));
        EditText opacity = input("Virtual keypad opacity (10 to 100)");
        opacity.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        opacity.setText(String.valueOf(current.buttonOpacity));
        CheckBox sound = new CheckBox(this);
        sound.setText(R.string.sound_enabled_saved_preference);
        sound.setTextColor(FG);
        sound.setChecked(current.soundEnabled);
        CheckBox keepAwake = new CheckBox(this);
        keepAwake.setText(R.string.keep_screen_awake_for_game);
        keepAwake.setTextColor(FG);
        keepAwake.setChecked(current.keepScreenOn);
        EditText orientation = input("Orientation: AUTO, PORTRAIT or LANDSCAPE");
        orientation.setText(current.orientation);
        EditText keymap = input("Key remap: AndroidCode=ReplacementCode, e.g. 29=62,22=66");
        keymap.setText(current.keymap);
        form.addView(fps);
        addTop(form, scale, 8);
        addTop(form, opacity, 8);
        addTop(form, sound, 4);
        addTop(form, keepAwake, 2);
        addTop(form, orientation, 8);
        addTop(form, keymap, 8);
        new AlertDialog.Builder(this)
                .setTitle("Game-specific settings")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    try {
                        ProfileSettings updated = new ProfileSettings(
                                Integer.parseInt(fps.getText().toString().trim()),
                                Float.parseFloat(scale.getText().toString().trim()),
                                sound.isChecked(), keepAwake.isChecked(),
                                Integer.parseInt(opacity.getText().toString().trim()),
                                orientation.getText().toString(),
                                keymap.getText().toString());
                        accountStore.setSettingsJson(profile.id, updated.encode());
                        invalidateProfileCache();
                        applyProfileSettings(profile.id, updated);
                        Toast.makeText(this, "Game settings saved for " + profile.displayName,
                                Toast.LENGTH_SHORT).show();
                    } catch (Exception error) {
                        Toast.makeText(this, "Invalid game setting: " + safeMessage(error),
                                Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }

    private void confirmRestartSession(AccountProfile profile) {
        new AlertDialog.Builder(this)
                .setTitle("Restart game session?")
                .setMessage("Only this profile's game worker will restart. Its saved profile, JAR and RMS data will be kept.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Restart", (dialog, which) -> restartProfileSession(profile))
                .show();
    }

    private void restartProfileSession(AccountProfile profile) {
        if (profile == null) return;
        tabController.maximize(profile.id);
        persistTabState();
        if (selectedPage != PAGE_PROFILES) showPage(PAGE_PROFILES);
        else refreshTabs();
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profile.id);
        if (lane == null || !sessionProcessManager.isProcessAlive(lane)) {
            launchProfile(profile, false);
            return;
        }
        long generation = sessionProcessManager.getGeneration(lane, profile.id);
        sessionRecoveryStore.markStopped(profile.id);
        sessionControlStore.clear(profile.id);
        com.trg.j2mehub.runtime.MacroStore.abortRecording(this, profile.id);
        attachedSessionSurfaces.remove(profile.id);
        resetSessionSurface(profile.id);

        Intent close = new Intent(SessionSurfaceProtocol.ACTION_CLOSE_SESSION)
                .setPackage(getPackageName())
                .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profile.id)
                .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation);
        sendBroadcast(close);
        refreshTabs();

        waitForWorkerExitAndRestart(profile.id, 0);
    }

    private void waitForWorkerExitAndRestart(long profileId, int attempt) {
        if (isFinishing() || isDestroyed()) return;
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profileId);
        boolean alive = lane != null && sessionProcessManager.isProcessAlive(lane);
        if (!alive) {
            if (lane != null) sessionProcessManager.release(lane, profileId);
            AccountProfile profile = findProfile(profileId);
            if (profile != null) {
                launchProfile(profile, true);
            }
            return;
        }
        if (attempt >= 40) {
            Toast.makeText(this,
                    "Previous worker is still shutting down. Retry the restart from this profile.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        mainHandler.postDelayed(() -> waitForWorkerExitAndRestart(profileId, attempt + 1), 250L);
    }

    private void setSessionPaused(long profileId, boolean paused) {
        SessionLanePool.Lane lane = sessionProcessManager.findLane(profileId);
        if (lane == null || !sessionProcessManager.isProcessAlive(lane)) {
            Toast.makeText(this, "This game session is not running.", Toast.LENGTH_SHORT).show();
            return;
        }
        long generation = sessionProcessManager.getGeneration(lane, profileId);
        Intent command = new Intent(paused
                ? SessionSurfaceProtocol.ACTION_PAUSE_SESSION
                : SessionSurfaceProtocol.ACTION_RESUME_SESSION)
                .setPackage(getPackageName())
                .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, generation);
        sendBroadcast(command);
        sessionControlStore.setPaused(profileId, paused);
        refreshProfileCards();
    }

    private void applyProfileSettings(long profileId, ProfileSettings settings) {
        if (settings == null) return;
        boolean foreground = tabController.isMaximized(profileId)
                && tabController.getActiveProfileId() == profileId;
        // Profile settings are persisted before this method is called. The
        // state-key cache makes this a no-op when values have not changed.
        appliedSessionSettings.remove(profileId);
        dispatchEffectiveProfileSettings(profileId, foreground);
    }

        @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;

        Uri uri = data.getData();
        if (requestCode == REQUEST_IMPORT_VAULT_JAR) {
            try {
                getContentResolver().takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) {
                // Vault copies the source into app-private storage immediately.
            }
            showVaultImportProgress();
            importExecutor.execute(() -> {
                Exception failure = null;
                VaultGame prepared = null;
                try {
                    GameAsset asset = new GameVault(getApplicationContext()).importJar(uri);
                    prepared = prepareVaultGame(new GameVault(getApplicationContext()), asset, "");
                } catch (Exception error) {
                    failure = error;
                }
                VaultGame result = prepared;
                Exception error = failure;
                mainHandler.post(() -> {
                    dismissVaultImportProgress();
                    if (isFinishing() || isDestroyed()) return;
                    refreshGameVaultCard();
                    refreshSessionCapacityCard();
                    if (error != null) {
                        Toast.makeText(this, "Game Vault import/conversion failed: "
                                + safeMessage(error), Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Converted game saved in Game Vault: "
                                + result.title, Toast.LENGTH_LONG).show();
                        showVaultGameDetails(result);
                    }
                });
            });
            return;
        }
        if (requestCode == REQUEST_EXPORT_DIAGNOSTICS) {
            Toast.makeText(this, "Preparing diagnostics report...",
                    Toast.LENGTH_SHORT).show();
            importExecutor.execute(() -> {
                try {
                    java.io.OutputStream output = getContentResolver().openOutputStream(uri, "w");
                    if (output == null) throw new java.io.IOException("Selected destination is not writable.");
                    try (java.io.OutputStream stream = output) {
                        com.trg.j2mehub.runtime.HubDiagnosticsExporter.write(
                                getApplicationContext(), accountStore, sessionProcessManager,
                                stream);
                    }
                    mainHandler.post(() -> Toast.makeText(this, "Diagnostics report exported.",
                            Toast.LENGTH_LONG).show());
                } catch (Exception error) {
                    mainHandler.post(() -> Toast.makeText(this,
                            "Diagnostics export failed: " + safeMessage(error),
                            Toast.LENGTH_LONG).show());
                }
            });
            return;
        }
        if (requestCode == REQUEST_EXPORT_PROFILE) {
            final long profileId = backupTargetProfileId;
            backupTargetProfileId = -1L;
            AccountProfile profile = findProfile(profileId);
            if (profile == null) return;
            Toast.makeText(this, "Exporting profile, JAR, and game data...",
                    Toast.LENGTH_SHORT).show();
            importExecutor.execute(() -> {
                try {
                    File sessionRoot = SessionStorageLayout.profileRoot(getFilesDir(), profile.id);
                    com.trg.j2mehub.data.ProfileBackupManager.exportProfile(
                            getApplicationContext(), profile, sessionRoot, uri);
                    mainHandler.post(() -> Toast.makeText(this, "Full profile backup exported.",
                            Toast.LENGTH_LONG).show());
                } catch (Exception error) {
                    mainHandler.post(() -> Toast.makeText(this,
                            "Backup export failed: " + safeMessage(error), Toast.LENGTH_LONG).show());
                }
            });
            return;
        }
        if (requestCode == REQUEST_IMPORT_BACKUP) {
            Toast.makeText(this, "Validating and restoring profile backup...",
                    Toast.LENGTH_SHORT).show();
            importExecutor.execute(() -> {
                try {
                    long restoredId = com.trg.j2mehub.data.ProfileBackupManager.restoreProfile(
                            getApplicationContext(), accountStore, uri);
                    mainHandler.post(() -> {
                        refreshProfileCards();
                        Toast.makeText(this, "Profile backup restored. Profile ID: "
                                + restoredId, Toast.LENGTH_LONG).show();
                    });
                } catch (Exception error) {
                    mainHandler.post(() -> Toast.makeText(this,
                            "Backup restore failed: " + safeMessage(error), Toast.LENGTH_LONG).show());
                }
            });
            return;
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        if (bytes < 1024L * 1024L) return (bytes / 1024L) + " KB";
        return String.format(java.util.Locale.ROOT, "%.1f MB",
                bytes / (1024.0 * 1024.0));
    }

    private void confirmDeleteSelected() {
        ArrayList<Long> selected = new ArrayList<>(selectedProfileIds);
        if (selected.isEmpty()) {
            Toast.makeText(this, "Select one or more accounts first.", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Delete selected accounts?")
                .setMessage("Remove " + selected.size()
                        + " selected profile(s) from this device? Game Vault files are kept.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    for (Long profileId : selected) {
                        AccountProfile profile = findProfile(profileId);
                        if (profile != null) removeProfile(profile);
                    }
                    selectedProfileIds.clear();
                    refreshProfileCards();
                })
                .show();
    }

    private void removeProfile(AccountProfile profile) {
        com.trg.j2mehub.runtime.ScheduledLaunchScheduler.cancel(this, profile.id);
        closeProfileSession(profile.id);
        com.trg.j2mehub.runtime.MacroStore.clearProfile(this, profile.id);
        sessionHealthStore.clear(profile.id);
        sessionControlStore.clear(profile.id);
        sessionRecoveryStore.markStopped(profile.id);
        accountStore.delete(profile.id);
        profileCache.remove(profile.id);
        selectedProfileIds.remove(profile.id);
    }

    private void confirmDelete(AccountProfile profile) {
        new AlertDialog.Builder(this)
                .setTitle("Remove profile?")
                .setMessage("Remove '" + profile.displayName
                        + "' from this device? The Game Vault game and its original JAR are kept.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", (dialog, which) -> {
                    removeProfile(profile);
                    refreshProfileCards();
                })
                .show();
    }

    private EditText input(String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextColor(FG);
        field.setHintTextColor(MUTED);
        field.setHint(hint);
        field.setPadding(dp(12), dp(10), dp(12), dp(10));
        field.setBackground(roundRect(PANEL_ALT, dp(10)));
        return field;
    }

    private LinearLayout panel() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(15), dp(15), dp(15));
        card.setBackground(roundRect(PANEL, dp(16)));
        return card;
    }

    private Button button(String label, int background, int foreground) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(foreground);
        button.setAllCaps(false);
        button.setBackground(roundRect(background, dp(12)));
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        return view;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private void addTop(LinearLayout parent, View child, int marginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(marginDp);
        parent.addView(child, params);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
