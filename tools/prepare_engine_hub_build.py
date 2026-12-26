#!/usr/bin/env python3
"""Prepare the pinned J2ME Loader source tree as the J2ME Hub app module.

This modifies only the checked-out submodule working tree during CI/builds.
The upstream gitlink stays pinned and the upstream repository is not rewritten.
"""
from __future__ import annotations

import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ENGINE = ROOT / "engine" / "J2ME-Loader"
EXPECTED_ENGINE_COMMIT = "4c6da8438d9226973820b3de902f35efc225d952"

ANDROID = "{http://schemas.android.com/apk/res/android}"
MAIN = "android.intent.action.MAIN"
LAUNCHER = "android.intent.category.LAUNCHER"
SESSION_ROOT_EXTRA = "com.trg.j2mehub.SESSION_ROOT"
KEEP_ALIVE_EXTRA = "com.trg.j2mehub.KEEP_ALIVE"
GAME_SHA256_EXTRA = "com.trg.j2mehub.GAME_SHA256"


def replace_once(text: str, old: str, new: str, label: str) -> str:
    if new in text:
        return text
    if old not in text:
        raise RuntimeError(f"Expected {label} anchor was not found.")
    return text.replace(old, new, 1)


def patch_gradle() -> None:
    path = ENGINE / "app" / "build.gradle.kts"
    text = path.read_text(encoding="utf-8")
    text = replace_once(
        text,
        '    namespace = "ru.playsoftware.j2meloader"\n',
        '''    namespace = "ru.playsoftware.j2meloader"

    // J2ME Hub account UI and its tests are overlaid from the parent repository.
    sourceSets {
        getByName("main") {
            java.srcDir(rootProject.file("app/src/main/java"))
            java.srcDir(rootProject.file("engine-overlay/java"))
            res.srcDir(rootProject.file("hub-res"))
        }
        getByName("test") {
            java.srcDir(rootProject.file("app/src/test/java"))
        }
    }
''',
        "engine source-set overlay",
    )
    text = replace_once(
        text,
        '        applicationId = "ru.playsoftware.j2meloader"',
        '        applicationId = "com.trg.j2mehub"',
        "Hub application ID",
    )
    text = replace_once(text, "        versionCode = 103", "        versionCode = 21", "Hub version code")
    text = replace_once(
        text,
        '        versionName = "1.9.1"',
        '        versionName = "0.8.0-trial1.8.10"',
        "Hub version name",
    )
    text = replace_once(
        text,
        "    defaultConfig {",
        """    lint {
        abortOnError = false
    }

    defaultConfig {""",
        "separate upstream lint debt from Hub-owned source gate",
    )
    text = replace_once(
        text,
        '            applicationIdSuffix = ".debug"',
        '            applicationIdSuffix = ".trial1810"',
        "side-by-side debug application ID",
    )
    text = text.replace('ResValue("JL-Debug", null)', 'ResValue("J2ME Hub Trial 1.8.10", null)')
    path.write_text(text, encoding="utf-8")


def patch_manifest() -> None:
    path = ENGINE / "app" / "src" / "main" / "AndroidManifest.xml"
    ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
    ET.register_namespace("tools", "http://schemas.android.com/tools")
    tree = ET.parse(path)
    root = tree.getroot()
    app = root.find("application")
    if app is None:
        raise RuntimeError("Upstream AndroidManifest.xml has no application element.")

    # Keep the upstream activity available for file/JAR intents, but move the
    # launcher entry point to the J2ME Hub account library.
    original_launcher = None
    for activity in list(app.findall("activity")):
        name = activity.attrib.get(ANDROID + "name", "")
        if name != ".MainActivity":
            continue
        for intent_filter in list(activity.findall("intent-filter")):
            actions = [node.attrib.get(ANDROID + "name") for node in intent_filter.findall("action")]
            categories = [node.attrib.get(ANDROID + "name") for node in intent_filter.findall("category")]
            if MAIN in actions and LAUNCHER in categories:
                activity.remove(intent_filter)
        original_launcher = activity

    def add_activity(name: str, **attrs: str) -> ET.Element:
        for existing in app.findall("activity"):
            if existing.attrib.get(ANDROID + "name") == name:
                return existing
        node = ET.Element("activity", {ANDROID + "name": name, **{ANDROID + k: v for k, v in attrs.items()}})
        app.append(node)
        return node

    def add_service(name: str, **attrs: str) -> ET.Element:
        for existing in app.findall("service"):
            if existing.attrib.get(ANDROID + "name") == name:
                return existing
        node = ET.Element("service", {ANDROID + "name": name, **{ANDROID + k: v for k, v in attrs.items()}})
        app.append(node)
        return node

    hub = add_activity(
        "com.trg.j2mehub.MainActivity",
        exported="true",
        launchMode="singleTask",
        configChanges="orientation|screenSize|keyboardHidden",
        screenOrientation="portrait",
    )
    if not hub.findall("intent-filter"):
        intent_filter = ET.SubElement(hub, "intent-filter")
        ET.SubElement(intent_filter, "action", {ANDROID + "name": MAIN})
        ET.SubElement(intent_filter, "category", {ANDROID + "name": LAUNCHER})

    worker_lanes = (
        ("One", ":hub_session_one"),
        ("Two", ":hub_session_two"),
        ("Three", ":hub_session_three"),
        ("Four", ":hub_session_four"),
        ("Five", ":hub_session_five"),
        ("Six", ":hub_session_six"),
    ) + tuple(
        (f"{index:02d}", f":hub_session_{index:02d}")
        for index in range(7, 33)
    )
    if len(worker_lanes) != 32 or len({process for _, process in worker_lanes}) != 32:
        raise RuntimeError("All 32 worker lanes must have unique process names.")

    for lane, process in worker_lanes:
        worker_source = ROOT / "engine-overlay" / "java" / "javax" / "microedition" / "shell" / f"Session{lane}Activity.java"
        if not worker_source.is_file():
            raise RuntimeError(f"Worker source is missing: {worker_source}")
        add_activity(
            f"javax.microedition.shell.Session{lane}Activity",
            exported="false",
            launchMode="standard",
            label="J2ME Hub",
            theme="@style/AppTheme.SessionHost",
            configChanges="orientation|screenSize|keyboardHidden|screenLayout|smallestScreenSize|uiMode",
            process=process,
        )

    for lane, process in worker_lanes:
        service_name = f"javax.microedition.shell.Session{lane}Activity$KeepAliveService"
        service = add_service(
            service_name,
            exported="false",
            process=process,
            foregroundServiceType="specialUse",
        )
        if not any(node.attrib.get(ANDROID + "name") == "android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
                   for node in service.findall("property")):
            ET.SubElement(service, "property", {
                ANDROID + "name": "android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE",
                ANDROID + "value": "Maintain a user-started J2ME game session while the user switches between account tabs.",
            })

    receiver_name = "com.trg.j2mehub.runtime.SessionExitedReceiver"
    receiver = None
    for existing in app.findall("receiver"):
        if existing.attrib.get(ANDROID + "name") == receiver_name:
            receiver = existing
            break
    if receiver is None:
        receiver = ET.SubElement(app, "receiver", {
            ANDROID + "name": receiver_name,
            ANDROID + "exported": "false",
        })

    macro_receiver_name = "com.trg.j2mehub.runtime.MacroCaptureReceiver"
    macro_receiver = None
    for existing in app.findall("receiver"):
        if existing.attrib.get(ANDROID + "name") == macro_receiver_name:
            macro_receiver = existing
            break
    if macro_receiver is None:
        macro_receiver = ET.SubElement(app, "receiver", {
            ANDROID + "name": macro_receiver_name,
            ANDROID + "exported": "false",
        })
    if not macro_receiver.findall("intent-filter"):
        filter_node = ET.SubElement(macro_receiver, "intent-filter")
        ET.SubElement(filter_node, "action", {
            ANDROID + "name": "com.trg.j2mehub.macro.KEY_CAPTURED"
        })

    schedule_receiver_name = "com.trg.j2mehub.runtime.ScheduledLaunchReceiver"
    if not any(node.attrib.get(ANDROID + "name") == schedule_receiver_name
               for node in app.findall("receiver")):
        ET.SubElement(app, "receiver", {
            ANDROID + "name": schedule_receiver_name,
            ANDROID + "exported": "false",
        })

    for permission in (
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_SPECIAL_USE"):
        if not any(node.attrib.get(ANDROID + "name") == permission
                   for node in root.findall("uses-permission")):
            ET.SubElement(root, "uses-permission", {
                ANDROID + "name": permission,
            })

    tree.write(path, encoding="utf-8", xml_declaration=True)

    # The Hub is the sole task root. Session workers remain process-isolated,
    # but join the Hub task and export their MIDlet view through a surface.
    checked_app = ET.parse(path).getroot().find("application")
    if checked_app is None:
        raise RuntimeError("Patched manifest has no application element.")
    activities = {
        node.attrib.get(ANDROID + "name"): node
        for node in checked_app.findall("activity")
    }
    hub = activities.get("com.trg.j2mehub.MainActivity")
    if hub is None or hub.attrib.get(ANDROID + "launchMode") != "singleTask":
        raise RuntimeError("Hub must remain the singleTask root Activity.")
    if hub.attrib.get(ANDROID + "screenOrientation") != "portrait":
        raise RuntimeError("Trial 1.8.10 Hub launcher must stay portrait.")

    launcher_count = 0
    for activity in checked_app.findall("activity"):
        for intent_filter in activity.findall("intent-filter"):
            actions = {node.attrib.get(ANDROID + "name") for node in intent_filter.findall("action")}
            categories = {node.attrib.get(ANDROID + "name") for node in intent_filter.findall("category")}
            if MAIN in actions and LAUNCHER in categories:
                launcher_count += 1
    if launcher_count != 1:
        raise RuntimeError(f"Expected exactly one launcher Activity, found {launcher_count}.")

    for lane, process in worker_lanes:
        worker = activities.get(f"javax.microedition.shell.Session{lane}Activity")
        if worker is None:
            raise RuntimeError(f"Session{lane}Activity is missing.")
        if worker.attrib.get(ANDROID + "launchMode") != "standard":
            raise RuntimeError(f"Session{lane}Activity must remain standard inside the Hub task.")
        if ANDROID + "taskAffinity" in worker.attrib:
            raise RuntimeError(f"Session{lane}Activity must not create a separate task.")
        if worker.attrib.get(ANDROID + "process") != process:
            raise RuntimeError(f"Session{lane}Activity lost its isolated worker process.")

    services = {
        node.attrib.get(ANDROID + "name"): node
        for node in checked_app.findall("service")
    }
    for lane, process in worker_lanes:
        service_name = f"javax.microedition.shell.Session{lane}Activity$KeepAliveService"
        service = services.get(service_name)
        if service is None or service.attrib.get(ANDROID + "process") != process:
            raise RuntimeError(f"Session{lane}KeepAliveService must run in its matching isolated worker process.")
        if service.attrib.get(ANDROID + "foregroundServiceType") != "specialUse":
            raise RuntimeError(f"Session{lane}KeepAliveService is missing specialUse foreground type.")


def patch_runtime() -> None:
    config_path = ENGINE / "app" / "src" / "main" / "java" / "ru" / "playsoftware" / "j2meloader" / "config" / "Config.java"
    config = config_path.read_text(encoding="utf-8")
    setter = '''\tpublic static void setSessionRoot(String path) {
\t\tif (path == null || path.trim().isEmpty()) {
\t\t\tthrow new IllegalArgumentException("Session root is required");
\t\t}
\t\tinitDirs(path);
\t}

'''
    config = replace_once(
        config,
        "\tpublic static String getEmulatorDir() {",
        setter + "\tpublic static String getEmulatorDir() {",
        "per-session Config root setter",
    )
    config_path.write_text(config, encoding="utf-8")

    activity_path = ENGINE / "app" / "src" / "main" / "java" / "javax" / "microedition" / "shell" / "MicroActivity.java"
    activity = activity_path.read_text(encoding="utf-8")
    activity = replace_once(
        activity,
        "\t\tIntent intent = getIntent();",
        f'''\t\tIntent intent = getIntent();
\t\tString hubSessionRoot = intent.getStringExtra("{SESSION_ROOT_EXTRA}");
\t\tif (hubSessionRoot != null && !hubSessionRoot.trim().isEmpty()) {{
\t\t\tConfig.setSessionRoot(hubSessionRoot);
\t\t}}
\t\tString hubGameSha256 = intent.getStringExtra("{GAME_SHA256_EXTRA}");''',
        "per-session root initialization",
    )
    activity = replace_once(
        activity,
        "\t\tinputMethodManager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);",
        "\t\tinputMethodManager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);\n\t\tif (!HubSurfaceHost.attach(this, view)) {\n\t\t\tfinish();\n\t\t\treturn;\n\t\t}",
        "attach MIDlet view to the Hub surface",
    )
    activity = replace_once(
        activity,
        "\tprivate void setOrientation(int orientation) {",
        f'''\tprivate void setOrientation(int orientation) {{
\t\t// The Hub owns orientation for its single task. Embedded workers must
\t\t// not rotate the account manager or force every open surface to relayout.
\t\tif (getIntent().getBooleanExtra("{KEEP_ALIVE_EXTRA}", false)) return;
''',
        "isolate embedded worker orientation from the Hub task",
    )
    activity = replace_once(
        activity,
        "\t@Override\n\tpublic void onPause() {",
        "\t@Override\n\tprotected void onNewIntent(Intent intent) {\n\t\tsuper.onNewIntent(intent);\n\t\tsetIntent(intent);\n\t\tif (binding != null && intent.hasExtra(\"com.trg.j2mehub.surface.DATA\")) {\n\t\t\tHubSurfaceHost.attach(this, binding.getRoot());\n\t\t}\n\t}\n\n\t@Override\n\tpublic void onPause() {",
        "reattach worker surface on Hub recreation",
    )
    activity = replace_once(
        activity,
        "\tprotected void onDestroy() {\n\t\t// Stop the MIDlet thread explicitly (fixes stuck audio)",
        "\tprotected void onDestroy() {\n\t\tHubSurfaceHost.release(this);\n\t\t// Stop the MIDlet thread explicitly (fixes stuck audio)",
        "release worker surface",
    )
    activity = replace_once(
        activity,
        "if (!pauseSuppressed && !pauseDisabled) {",
        f'''if (!pauseSuppressed && !pauseDisabled &&
\t\t\t\t!getIntent().getBooleanExtra("{KEEP_ALIVE_EXTRA}", false)) {{''',
        "Hub instant-switch keep-alive behavior",
    )
    activity = replace_once(
        activity,
        "\tpublic void setCurrent(Displayable displayable) {",
        f"""\tpublic void applyHubProfileSettings(int fps, float scale, boolean keepScreenOn,
\t\t\tint opacity, String orientation) {{
\t\tif (microLoader != null) microLoader.setLimitFps(fps <= 0 ? -1 : fps);
\t\tif (binding != null) {{
\t\t\tfloat safeScale = Math.max(0.5f, Math.min(1.0f, scale));
\t\t\tbinding.displayableContainer.setScaleX(safeScale);
\t\t\tbinding.displayableContainer.setScaleY(safeScale);
\t\t\tbinding.overlayView.setAlpha(Math.max(0.1f, Math.min(1.0f, opacity / 100.0f)));
\t\t}}
\t\tif (keepScreenOn) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
\t\telse getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
\t\t// Profile orientation is retained, but an embedded worker cannot rotate
\t\t// the shared Hub task or force other sessions to relayout/recreate surfaces.
\t\tif (!getIntent().getBooleanExtra("{KEEP_ALIVE_EXTRA}", false)) {{
\t\t\tif ("PORTRAIT".equalsIgnoreCase(orientation)) {{
\t\t\t\tsetRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
\t\t\t}} else if ("LANDSCAPE".equalsIgnoreCase(orientation)) {{
\t\t\t\tsetRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
\t\t\t}} else {{
\t\t\t\tsetRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
\t\t\t}}
\t\t}}
\t}}

\tpublic void setCurrent(Displayable displayable) {{""",
        "per-profile runtime FPS, scaling, opacity, and Hub-safe orientation handling",
    )
    activity = replace_once(
        activity,
        "microLoader = new MicroLoader(this, appPath);",
        "microLoader = new MicroLoader(this, appPath, hubGameSha256);",
        "pass Game Vault identity into the per-profile loader",
    )
    activity_path.write_text(activity, encoding="utf-8")

    # A hidden SurfaceView can release its child SurfacePackage while the
    # KEEP_ALIVE MIDlet process continues farming. Explicitly release the
    # worker-side SurfaceControlViewHost after its background render settings
    # are applied; a later onNewIntent attaches a fresh host token.
    worker_activity_dir = ROOT / "engine-overlay" / "java" / "javax" / "microedition" / "shell"
    worker_paths = sorted(worker_activity_dir.glob("Session*Activity.java"))
    if len(worker_paths) != 32:
        raise RuntimeError(f"Expected 32 session worker templates, found {len(worker_paths)}.")

    for worker_path in worker_paths:
        worker_activity = worker_path.read_text(encoding="utf-8")
        worker_activity = replace_once(
            worker_activity,
            "    private long hubSessionGeneration;\n",
            "    private long hubSessionGeneration;\n    private long hubSettingsRevision;\n",
            f"settings revision field for {worker_path.stem}",
        )
        worker_activity = replace_once(
            worker_activity,
            "        hubSessionGeneration = getIntent().getLongExtra(\n                SessionProcessManager.EXTRA_SESSION_GENERATION, 0L);\n        IntentFilter filter = new IntentFilter();",
            "        hubSessionGeneration = getIntent().getLongExtra(\n                SessionProcessManager.EXTRA_SESSION_GENERATION, 0L);\n        hubSettingsRevision = getIntent().getLongExtra(SessionSurfaceProtocol.EXTRA_SETTINGS_REVISION, 0L);\n        HubSessionKeepAliveService.start(this, KeepAliveService.class, hubProfileId, getIntent().getStringExtra(SessionProcessManager.EXTRA_PROFILE_NAME));\n        IntentFilter filter = new IntentFilter();",
            f"initial settings revision and keep-alive service for {worker_path.stem}",
        )
        worker_activity = replace_once(
            worker_activity,
            "            } else if (SessionSurfaceProtocol.ACTION_APPLY_SETTINGS.equals(intent.getAction())) {\n",
            "            } else if (SessionSurfaceProtocol.ACTION_APPLY_SETTINGS.equals(intent.getAction())) {\n                long requestedRevision = intent.getLongExtra(SessionSurfaceProtocol.EXTRA_SETTINGS_REVISION, hubSettingsRevision);\n                if (requestedRevision < hubSettingsRevision) return;\n                hubSettingsRevision = requestedRevision;\n",
            f"ignore stale settings broadcasts for {worker_path.stem}",
        )
        receiver_settings_end = "                        intent.getStringExtra(SessionSurfaceProtocol.EXTRA_ORIENTATION));"
        worker_activity = replace_once(
            worker_activity,
            receiver_settings_end + "\n            }\n        }\n    };",
            receiver_settings_end + f"""
                if (intent.getBooleanExtra(SessionSurfaceProtocol.EXTRA_BACKGROUND, false)) {{
                    HubSurfaceHost.release({worker_path.stem}.this);
                }}
            }}
        }}
    }};""",
            f"release background display host for {worker_path.stem}",
        )
        worker_activity = replace_once(
            worker_activity,
            "    protected void onNewIntent(Intent intent) {\n        super.onNewIntent(intent);",
            "    protected void onNewIntent(Intent intent) {\n        hubSettingsRevision = Math.max(hubSettingsRevision, intent.getLongExtra(SessionSurfaceProtocol.EXTRA_SETTINGS_REVISION, hubSettingsRevision));\n        super.onNewIntent(intent);",
            f"advance settings revision before surface reattach for {worker_path.stem}",
        )
        worker_activity = replace_once(
            worker_activity,
            "        hubSessionGeneration = intent.getLongExtra(\n                SessionProcessManager.EXTRA_SESSION_GENERATION, hubSessionGeneration);",
            "        hubSessionGeneration = intent.getLongExtra(\n                SessionProcessManager.EXTRA_SESSION_GENERATION, hubSessionGeneration);\n        HubSessionKeepAliveService.start(this, KeepAliveService.class, hubProfileId, intent.getStringExtra(SessionProcessManager.EXTRA_PROFILE_NAME));",
            f"refresh keep-alive service identity for {worker_path.stem}",
        )
        worker_activity = replace_once(
            worker_activity,
            "        notifyHubSessionExited();\n        super.onDestroy();",
            "        notifyHubSessionExited();\n        HubSessionKeepAliveService.stop(this, KeepAliveService.class);\n        super.onDestroy();",
            f"stop keep-alive service on {worker_path.stem} shutdown",
        )
        service_class = "public static final class KeepAliveService extends HubSessionKeepAliveService {}"
        if service_class not in worker_activity:
            insert_at = worker_activity.rfind("\n}")
            if insert_at < 0:
                raise RuntimeError(f"Could not add keep-alive component to {worker_path.stem}.")
            worker_activity = worker_activity[:insert_at] + "\n    " + service_class + "\n" + worker_activity[insert_at:]
        worker_path.write_text(worker_activity, encoding="utf-8")
        verified_worker = worker_path.read_text(encoding="utf-8")
        required_hooks = (
            "hubSettingsRevision",
            "HubSessionKeepAliveService.start(this, KeepAliveService.class",
            "HubSessionKeepAliveService.stop(this, KeepAliveService.class)",
            "HubSurfaceHost.release(",
            "requestedRevision < hubSettingsRevision",
        )
        missing_hooks = [hook for hook in required_hooks if hook not in verified_worker]
        if missing_hooks:
            raise RuntimeError(
                f"{worker_path.stem} is missing required Hub lifecycle hooks: "
                + ", ".join(missing_hooks)
            )

    loader_path = ENGINE / "app" / "src" / "main" / "java" / "javax" / "microedition" / "shell" / "MicroLoader.java"
    loader = loader_path.read_text(encoding="utf-8")
    loader = replace_once(
        loader,
        "\tprivate final String appDirName;\n",
        "\tprivate final String appDirName;\n\tprivate final String hubGameSha256;\n",
        "profile-specific dex cache identity field",
    )
    loader = replace_once(
        loader,
        "\tMicroLoader(Context context, String appPath) {\n\t\tthis.context = context;",
        "\tMicroLoader(Context context, String appPath, String hubGameSha256) {\n\t\tthis.context = context;\n\t\tthis.hubGameSha256 = hubGameSha256 != null && hubGameSha256.matches(\"[a-f0-9]{64}\") ? hubGameSha256 : null;",
        "per-profile Game Vault hash constructor",
    )
    loader = replace_once(
        loader,
        "\t\tworkDir = converted.getParent();",
        "\t\tworkDir = this.hubGameSha256 != null ? Config.getEmulatorDir() : converted.getParent();",
        "keep J2ME config, shader and soundbank paths private to each Hub profile",
    )
    loader = replace_once(
        loader,
        """\t\t\tFile dexSource = new File(appDir, Config.MIDLET_DEX_FILE);
\t\t\tFile codeCacheDir = ContextCompat.getCodeCacheDir(context);
\t\t\tFile dexOptDir = new File(codeCacheDir, Config.DEX_OPT_CACHE_DIR);
\t\t\tif (dexOptDir.exists()) {
\t\t\t\tFileUtils.clearDirectory(dexOptDir);
\t\t\t} else if (!dexOptDir.mkdir()) {
\t\t\t\tthrow new IOException("Can't create directory: [" + dexOptDir + ']');
\t\t\t}
\t\t\tFile dexCache = new File(dexOptDir, appDirName);
\t\t\tFilesKt.copyTo(dexSource, dexCache, true, ConstantsKt.DEFAULT_BUFFER_SIZE);""",
        """\t\t\tFile dexSource = new File(appDir, Config.MIDLET_DEX_FILE);
\t\t\tFile codeCacheDir = ContextCompat.getCodeCacheDir(context);
\t\t\tFile dexOptDir;
\t\t\tFile dexCache;
\t\t\tif (hubGameSha256 != null) {
\t\t\t\tString profileRootName = new File(Config.getEmulatorDir()).getName();
\t\t\t\tdexOptDir = new File(new File(new File(codeCacheDir, "j2mehub"), BuildConfig.VERSION_NAME),
\t\t\t\t\t\tprofileRootName + File.separator + hubGameSha256);
\t\t\t\tif (!dexOptDir.isDirectory() && !dexOptDir.mkdirs()) {
\t\t\t\t\tthrow new IOException("Can't create profile-specific dex cache: [" + dexOptDir + ']');
\t\t\t\t}
\t\t\t\tdexCache = new File(dexOptDir, "converted.dex");
\t\t\t\tFile readyMarker = new File(dexOptDir, "cache.ready");
\t\t\t\tif (!readyMarker.isFile() || !dexCache.isFile() || dexCache.length() != dexSource.length()) {
\t\t\t\t\tif (dexCache.exists() && !dexCache.delete()) {
\t\t\t\t\t\tthrow new IOException("Can't replace profile-specific dex cache: [" + dexCache + ']');
\t\t\t\t\t}
\t\t\t\t\tif (readyMarker.exists() && !readyMarker.delete()) {
\t\t\t\t\t\tthrow new IOException("Can't reset profile-specific dex cache marker: [" + readyMarker + ']');
\t\t\t\t\t}
\t\t\t\t\tFile tempDex = new File(dexOptDir, "converted.dex.tmp");
\t\t\t\t\tif (tempDex.exists() && !tempDex.delete()) {
\t\t\t\t\t\tthrow new IOException("Can't remove incomplete dex cache: [" + tempDex + ']');
\t\t\t\t\t}
\t\t\t\t\tFilesKt.copyTo(dexSource, tempDex, false, ConstantsKt.DEFAULT_BUFFER_SIZE);
\t\t\t\t\tif (tempDex.length() != dexSource.length() || !tempDex.renameTo(dexCache)) {
\t\t\t\t\t\tthrow new IOException("Can't finalize profile-specific dex cache: [" + dexCache + ']');
\t\t\t\t\t}
\t\t\t\t\tif (!readyMarker.createNewFile()) {
\t\t\t\t\t\tthrow new IOException("Can't mark profile-specific dex cache ready: [" + readyMarker + ']');
\t\t\t\t\t}
\t\t\t\t}
\t\t\t} else {
\t\t\t\tdexOptDir = new File(codeCacheDir, Config.DEX_OPT_CACHE_DIR);
\t\t\t\tif (dexOptDir.exists()) {
\t\t\t\t\tFileUtils.clearDirectory(dexOptDir);
\t\t\t\t} else if (!dexOptDir.mkdir()) {
\t\t\t\t\tthrow new IOException("Can't create directory: [" + dexOptDir + ']');
\t\t\t\t}
\t\t\t\tdexCache = new File(dexOptDir, appDirName);
\t\t\t\tFilesKt.copyTo(dexSource, dexCache, true, ConstantsKt.DEFAULT_BUFFER_SIZE);
\t\t\t}""",
        "profile-scoped reusable dex optimization cache",
    )
    loader_path.write_text(loader, encoding="utf-8")

    class_loader_path = ENGINE / "app" / "src" / "main" / "java" / "javax" / "microedition" / "shell" / "AppClassLoader.java"
    class_loader = class_loader_path.read_text(encoding="utf-8")
    class_loader = replace_once(
        class_loader,
        "\t\tdataDir = appDir.getParentFile().getParent() + Config.MIDLET_DATA_DIR + appDir.getName();",
        "\t\tdataDir = new File(Config.getDataDir(), appDir.getName()).getAbsolutePath();",
        "keep RMS/private data rooted under the profile session even when app assets are shared from Game Vault",
    )
    class_loader_path.write_text(class_loader, encoding="utf-8")

def verify() -> None:
    result = subprocess.run(
        ["git", "-C", str(ENGINE), "rev-parse", "HEAD"],
        check=True, text=True, capture_output=True,
    ).stdout.strip()
    if result != EXPECTED_ENGINE_COMMIT:
        raise RuntimeError(f"Unexpected J2ME Loader revision: {result}")
    print(f"Prepared J2ME Hub engine overlay against {result}")


def main() -> int:
    if not ENGINE.is_dir():
        raise RuntimeError("Pinned engine submodule is missing; checkout with submodules enabled.")
    verify()
    patch_gradle()
    patch_manifest()
    patch_runtime()
    print("Engine source-set, Hub launcher, isolated session activities, and session-root hooks prepared.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as error:
        print(f"prepare_engine_hub_build: {error}", file=sys.stderr)
        raise SystemExit(1)
