package com.pp.gossiphub;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

public final class RootMemWorker {
    private static final byte TYPE_INT = 1;
    private static final byte TYPE_DBL = 2;
    private static final byte TYPE_I64 = 3;
    private static final byte TYPE_DB_NODE = 4;
    private static final byte TYPE_DB_BUY_NODE = 5;
    private static final byte TYPE_FLT = 6;
    private static final int MAX_HITS = 150000;

    private static volatile long cachedPtrZero = 0L;
    private static volatile long cachedStrPtr = 0L;
    private static volatile long cachedStrVal = -1L;

    private static volatile int targetPid = -1;
    private static volatile String targetProcName = "";
    private static long[] hitAddrs = new long[0];
    private static byte[] hitTypes = new byte[0];
    private static int hitCount = 0;

    private static long[] goldAddrs = new long[0];
    private static byte[] goldTypes = new byte[0];
    private static int goldCount = 0;
    private static long[] gemAddrs = new long[0];
    private static byte[] gemTypes = new byte[0];
    private static int gemCount = 0;
    private static long[] levelAddrs = new long[0];
    private static byte[] levelTypes = new byte[0];
    private static int levelCount = 0;
    private static long[] expAddrs = new long[0];
    private static byte[] expTypes = new byte[0];
    private static int expCount = 0;
    private static volatile int cachedCurLevel = 1;
    private static volatile int dynamicMaxLevelHint = 0;

    private static final class PrefTarget {
        final File file;
        final String keyName;
        final String valType; // "int", "long", "float", "str", "json"
        final double curVal;
        PrefTarget(File f, String k, String vt, double v) {
            file = f; keyName = k; valType = vt; curVal = v;
        }
    }
    private static final List<PrefTarget> prefEnTargets = new ArrayList<>();
    private static final List<PrefTarget> prefGoldTargets = new ArrayList<>();
    private static final List<PrefTarget> prefGemTargets = new ArrayList<>();
    private static final List<PrefTarget> prefLevelTargets = new ArrayList<>();

    private static volatile boolean freezeEnOn = false;
    private static volatile double freezeEnVal = 999.0;
    private static volatile boolean freezeGoldOn = false;
    private static volatile double freezeGoldVal = 10000.0;
    private static volatile boolean freezeGemOn = false;
    private static volatile double freezeGemVal = 10000.0;
    private static volatile boolean serveLockOn = false;
    private static volatile long serveLockVal = 10000L;
    private static volatile long lastServeReapplyMs = 0L;
    private static Thread freezeThread = null;
    private static volatile java.io.PrintStream outPipe = System.out;
    private static volatile boolean autoTapping = false;
    private static volatile int tapX = 560;
    private static volatile int tapY = 825;
    private static volatile int screenW = 900;
    private static volatile int screenH = 1600;
    private static volatile int tapMs = 420;
    private static volatile String activeGameId = "gossipharbor";
    private static volatile String activeGamePkg = "com.mergegames.gossipharbor";
    private static volatile int popL = 0, popT = 0, popR = 0, popB = 0;
    private static Thread tapThread = null;
    private static volatile int cachedBoardPid = -1;
    private static volatile long cachedMapItemsPtr = 0;
    private static volatile long cachedOrdersPtr = 0;
    private static List<long[]> cachedBoardRanges = null;
    private static java.util.HashSet<Long> cSCode, cSPos, cSX, cSY, cSComp;
    private static java.util.HashSet<Long> cSReqs, cSFills, cSState, cSWP, cSCodeKey, cSRest;

    private static void emit(String msg) {
        java.io.PrintStream p = outPipe;
        if (p != null) {
            p.println(msg);
            p.flush();
        }
    }

    public static void main(String[] args) {
        if (args == null || args.length == 0 || !Guard.verifyCli(args[0])) {
            emit("E|Guard check failed");
            return;
        }
        runPipe(System.in, System.out);
    }

    public static void runDirectPipe(java.io.InputStream inStream, java.io.PrintStream outStream) {
        runPipe(inStream, outStream);
    }

    private static void runPipe(java.io.InputStream inStream, java.io.PrintStream outStream) {
        outPipe = (outStream != null) ? outStream : System.out;
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(inStream, "UTF-8"));
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) continue;
                String[] parts = line.split("\\|", -1);
                String cmd = parts[0];
                if ("QUIT".equals(cmd)) {
                    stopFreeze();
                    stopAutoTap();
                    break;
                } else if ("SETGAME".equals(cmd) && parts.length >= 3) {
                    String ng = parts[1].trim().toLowerCase();
                    String np = parts[2].trim();
                    if (!ng.equals(activeGameId) || !np.equals(activeGamePkg)) {
                        stopFreeze();
                        stopAutoTap();
                        activeGameId = ng;
                        activeGamePkg = np;
                        targetPid = -1;
                        targetProcName = "";
                        hitCount = 0; hitAddrs = new long[0]; hitTypes = new byte[0];
                        goldCount = 0; goldAddrs = new long[0]; goldTypes = new byte[0];
                        gemCount = 0; gemAddrs = new long[0]; gemTypes = new byte[0];
                        levelCount = 0; levelAddrs = new long[0]; levelTypes = new byte[0];
                        expCount = 0; expAddrs = new long[0]; expTypes = new byte[0];
                        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
                        cachedCurLevel = 1; dynamicMaxLevelHint = 0;
                    }
                } else if ("ATTACH".equals(cmd)) {
                    handleAttach();
                } else if ("AUTO_FIND".equals(cmd)) {
                    handleAutoFind();
                } else if ("RESET".equals(cmd)) {
                    stopFreeze();
                    hitCount = 0;
                    hitAddrs = new long[0];
                    hitTypes = new byte[0];
                    goldCount = 0;
                    goldAddrs = new long[0];
                    goldTypes = new byte[0];
                    gemCount = 0;
                    gemAddrs = new long[0];
                    gemTypes = new byte[0];
                    levelCount = 0;
                    levelAddrs = new long[0];
                    levelTypes = new byte[0];
                    expCount = 0;
                    expAddrs = new long[0];
                    expTypes = new byte[0];
                    prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
                    emit("K|RESET");
                } else if ("SCAN".equals(cmd) && parts.length >= 3) {
                    String skind = parts.length >= 4 ? parts[3] : "ENERGY";
                    handleScan(parts[1], parts[2], skind);
                } else if ("REFINE".equals(cmd) && parts.length >= 2) {
                    String rkind = parts.length >= 3 ? parts[2] : "ENERGY";
                    handleRefine(parts[1], rkind);
                } else if ("SET".equals(cmd) && parts.length >= 2) {
                    boolean force = parts.length >= 3 && "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : "ENERGY";
                    handleSet(parts[1], force, kind);
                } else if ("SET_LEVEL".equals(cmd) && parts.length >= 2) {
                    handleSetLevel(parts[1]);
                } else if ("BOOST_ALL".equals(cmd) && parts.length >= 4) {
                    handleBoostAll(parts[1], parts[2], parts[3]);
                } else if ("SERVE_BOOST".equals(cmd) && parts.length >= 2) {
                    handleServeBoost(parts[1]);
                } else if ("SET_SPEED".equals(cmd) && parts.length >= 2) {
                    try {
                        int ms = Integer.parseInt(parts[1].trim());
                        tapMs = Math.max(150, Math.min(1200, ms));
                        emit("SPD|" + tapMs);
                    } catch (Throwable ignored) {}
                } else if ("FREEZE".equals(cmd) && parts.length >= 3) {
                    boolean on = "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : "ENERGY";
                    handleFreeze(parts[1], on, kind);
                } else if ("POPUP".equals(cmd) && parts.length >= 5) {
                    try {
                        popL = Integer.parseInt(parts[1].trim());
                        popT = Integer.parseInt(parts[2].trim());
                        popR = Integer.parseInt(parts[3].trim());
                        popB = Integer.parseInt(parts[4].trim());
                    } catch (Throwable ignored) {}
                } else if ("AUTOTAP".equals(cmd) && parts.length >= 6) {
                    handleAutoTap(parts[1], parts[2], parts[3], parts[4], parts[5]);
                } else if ("AUTOTAP".equals(cmd) && parts.length >= 4) {
                    handleAutoTap(parts[1], parts[2], "900", "1600", parts[3]);
                } else if ("STOP_AUTOTAP".equals(cmd)) {
                    stopAutoTap();
                    emit("AT|0");
                } else {
                    emit("E|Unknown command");
                }
            }
        } catch (Throwable t) {
            emit("E|" + t.getMessage());
        }
    }

    private static String readCmdline(File f) {
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            byte[] b = new byte[256];
            int n = fis.read(b);
            if (n <= 0) return "";
            int end = n;
            for (int i = 0; i < n; i++) {
                if (b[i] == 0) {
                    end = i;
                    break;
                }
            }
            return new String(b, 0, end, "UTF-8").trim();
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    private static boolean isRocketHit() {
        return "rockethit".equals(activeGameId) || "com.rocket.hit".equals(activeGamePkg);
    }

    private static boolean isCcMode() {
        return "chaoscruiser".equals(activeGameId) || "com.RayGaming.ChaosCruiser".equals(activeGamePkg);
    }

    private static boolean isCmtMode() {
        return "cryptominer".equals(activeGameId) || "com.mysterytag.cryptominer".equals(activeGamePkg);
    }

    private static boolean isPinJamMode() {
        return "pinjam".equals(activeGameId) || "com.pin.jam".equals(activeGamePkg);
    }

    private static boolean isDragonDownMode() {
        return "dragondown".equals(activeGameId) || "com.game.dragondown".equals(activeGamePkg);
    }

    private static boolean isWaveholdMode() {
        return "wavehold".equals(activeGameId) || "com.and.aym.wls".equals(activeGamePkg);
    }

    private static boolean isCrazyAimMode() {
        return "crazyaim".equals(activeGameId) || "com.game.crazy.aim".equals(activeGamePkg);
    }

    private static boolean isPenguinFrostMode() {
        return "penguinfrost".equals(activeGameId) || "com.penguin.frost.fall.dg".equals(activeGamePkg);
    }

    private static boolean isDeepSeaDiverMode() {
        return "deepseadiver".equals(activeGameId) || "com.deep.sea.diver.dg".equals(activeGamePkg);
    }

    private static boolean isGossipMode() {
        return "gossipharbor".equals(activeGameId) || "com.mergegames.gossipharbor".equals(activeGamePkg);
    }

    private static boolean isScannerGame() {
        return !isGossipMode();
    }

    private static int getGameMaxLevel() {
        if (dynamicMaxLevelHint >= 5 && dynamicMaxLevelHint <= 1000) {
            return dynamicMaxLevelHint;
        }
        if (isRocketHit()) return 250;
        if (isCcMode()) return 100;
        if (isCmtMode()) return 200;
        if (isPinJamMode()) return 250;
        if (isDragonDownMode()) return 250;
        if (isWaveholdMode()) return 250;
        if (isCrazyAimMode()) return 250;
        if (isPenguinFrostMode()) return 250;
        if (isDeepSeaDiverMode()) return 250;
        if (isGossipMode()) return 200;
        return 150;
    }

    private static String activeGameLabel() {
        if (isRocketHit()) return "Rocket Hit";
        if (isCcMode()) return "Chaos Cruiser";
        if (isCmtMode()) return "Crypto Miner Tycoon";
        if (isPinJamMode()) return "Pin Jam";
        if (isDragonDownMode()) return "Dragon Down";
        if (isWaveholdMode()) return "Wavehold:Last Stand";
        if (isCrazyAimMode()) return "Crazy Aim";
        if (isPenguinFrostMode()) return "Penguin Frost Fall";
        if (isDeepSeaDiverMode()) return "Deep Sea Diver";
        if (isGossipMode()) return "Gossip Harbor";
        return activeGameId.isEmpty() ? "Game" : activeGameId;
    }

    private static boolean findTargetProcess() {
        File procDir = new File("/proc");
        File[] entries = procDir.listFiles();
        if (entries == null) return false;
        int mainPid = -1;
        String mainName = "";
        int gamePid = -1;
        String gameName = "";
        final boolean singleProc = isScannerGame();
        for (File e : entries) {
            String name = e.getName();
            if (name.length() == 0 || name.charAt(0) < '0' || name.charAt(0) > '9') continue;
            File cmdFile = new File(e, "cmdline");
            if (!cmdFile.exists()) continue;
            String cmd = readCmdline(cmdFile);
            if (singleProc) {
                if (activeGamePkg.equals(cmd)
                        || (isRocketHit() && "com.rocket.hit".equals(cmd))
                        || (isCcMode() && "com.RayGaming.ChaosCruiser".equals(cmd))
                        || (isCmtMode() && "com.mysterytag.cryptominer".equals(cmd))
                        || (isPinJamMode() && "com.pin.jam".equals(cmd))
                        || (isDragonDownMode() && "com.game.dragondown".equals(cmd))
                        || (isWaveholdMode() && "com.and.aym.wls".equals(cmd))
                        || (isCrazyAimMode() && "com.game.crazy.aim".equals(cmd))
                        || (isPenguinFrostMode() && "com.penguin.frost.fall.dg".equals(cmd))
                        || (isDeepSeaDiverMode() && "com.deep.sea.diver.dg".equals(cmd))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                }
            } else {
                if ("com.mergegames.gossipharbor:Game".equals(cmd)
                        || (cmd.contains("gossipharbor") && cmd.contains(":Game"))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                } else if ("com.mergegames.gossipharbor".equals(cmd) || cmd.contains("gossipharbor")) {
                    try {
                        mainPid = Integer.parseInt(name);
                        mainName = cmd;
                    } catch (Throwable ignored) {}
                }
            }
        }
        if (gamePid > 0) {
            targetPid = gamePid;
            targetProcName = gameName;
            return true;
        }
        if (mainPid > 0) {
            targetPid = mainPid;
            targetProcName = mainName;
            return true;
        }
        targetPid = -1;
        targetProcName = "";
        return false;
    }

    private static void handleAttach() {
        stopFreeze();
        final boolean singleProc = isScannerGame();
        for (int attempt = 0; attempt < 5; attempt++) {
            if (!findTargetProcess()) {
                if (attempt == 0) {
                    try { Thread.sleep(250); } catch (InterruptedException ignored) { break; }
                    continue;
                }
                emit("E|" + activeGameLabel() + " is not running");
                return;
            }
            if (singleProc || targetProcName.endsWith(":Game") || attempt == 4) {
                break;
            }
            try { Thread.sleep(350); } catch (InterruptedException ignored) { break; }
        }
        emit("P|" + targetPid + "|" + targetProcName);
    }

    private static boolean ensureAttached() {
        if (isScannerGame()) {
            if (targetPid > 0 && new File("/proc/" + targetPid + "/maps").exists()) {
                return true;
            }
        } else if (targetPid > 0 && targetProcName.endsWith(":Game") && new File("/proc/" + targetPid + "/maps").exists()) {
            return true;
        }
        int prevPid = targetPid;
        boolean ok = findTargetProcess();
        if (ok && targetPid != prevPid) {
            emit("P|" + targetPid + "|" + targetProcName);
        }
        return ok;
    }

    private static List<long[]> readWritableRanges(int pid, boolean strictHeapOnly) throws Exception {
        List<long[]> out = new ArrayList<>();
        List<long[]> anonFallback = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader("/proc/" + pid + "/maps"));
        String line;
        while ((line = br.readLine()) != null) {
            if (!line.contains(" rw-p ")) continue;
            if (line.contains("/dev/") || line.contains("/system/") || line.contains("/vendor/")
                    || line.contains("dalvik-") || line.contains(".apk") || line.contains(".odex")
                    || line.contains(".art") || line.contains(".ttf") || line.contains("ashmem")
                    || line.contains("kgsl") || line.contains("libmonochrome") || line.contains("[stack")) {
                continue;
            }
            boolean isNamedLuaHeap = line.contains("[anon:libc_malloc]")
                    || line.contains("[anon:Mem_")
                    || line.contains("[anon:scudo")
                    || line.contains("[anon:jemalloc");
            if (!isNamedLuaHeap) {
                String[] toks = line.trim().split("\\s+", 6);
                boolean isBareAnon = (toks.length < 6 || toks[5].trim().length() == 0);
                if (!isBareAnon && strictHeapOnly) continue;
                int sp = line.indexOf(' ');
                int dash = line.indexOf('-');
                if (dash <= 0 || sp <= dash) continue;
                long s = Long.parseLong(line.substring(0, dash), 16);
                long e = Long.parseLong(line.substring(dash + 1, sp), 16);
                long len = e - s;
                if (len > 0 && len <= 64L * 1024L * 1024L) {
                    if (strictHeapOnly && isBareAnon) {
                        anonFallback.add(new long[] { s, len });
                    } else if (!strictHeapOnly) {
                        out.add(new long[] { s, len });
                    }
                }
                continue;
            }
            int sp = line.indexOf(' ');
            int dash = line.indexOf('-');
            if (dash <= 0 || sp <= dash) continue;
            long s = Long.parseLong(line.substring(0, dash), 16);
            long e = Long.parseLong(line.substring(dash + 1, sp), 16);
            long len = e - s;
            if (len > 0 && len <= 64L * 1024L * 1024L) {
                out.add(new long[] { s, len });
            }
        }
        br.close();
        if (out.size() < 4 && !anonFallback.isEmpty()) {
            out.addAll(anonFallback);
        }
        return out;
    }

    private static boolean matchCStr(byte[] buf, int off, int n, byte[] pat) {
        if (off + pat.length >= n) return false;
        for (int k = 0; k < pat.length; k++) {
            if (buf[off + k] != pat[k]) return false;
        }
        return buf[off + pat.length] == 0;
    }

    // Zero-input structural + dynamic xLua finder for Gossip Harbor (:Game).
    // Scans [anon:libc_malloc] + [anon:Mem_*] at MIN_PRIORITY so the game stays lag-free.
    private static void handleAutoFind() {
        stopFreeze();
        if (isRocketHit()) {
            handleAutoFindRocketHit();
            return;
        }
        if (isCcMode() || isCmtMode()) {
            handleAutoFindCc();
            return;
        }
        if (!ensureAttached()) {
            emit("E|Gossip Harbor is not running");
            return;
        }
        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            RandomAccessFile memProbe = null;
            try {
                memProbe = new RandomAccessFile("/proc/" + pid + "/mem", "rw");
            } catch (Throwable permEx) {
                emit("E|Root/VM Root required (turn Root ON in VM Settings)");
                return;
            } finally {
                if (memProbe != null) try { memProbe.close(); } catch (Throwable ignored) {}
            }
            final List<long[]> ranges = readWritableRanges(pid, true);
            if (ranges.isEmpty()) {
                emit("E|No readable memory yet");
                return;
            }

            final byte[] bEnergy = "energy".getBytes("ASCII");
            final byte[] bEnergyVal = "energyValue".getBytes("ASCII");
            final byte[] bLastEnergy = "m_lastEnergy".getBytes("ASCII");
            final byte[] bMValue = "m_value".getBytes("ASCII");
            final byte[] bAnimTo = "m_iTextAnimationTo".getBytes("ASCII");
            final byte[] bPropType = "ePropertyType".getBytes("ASCII");
            final byte[] bGold = "gold".getBytes("ASCII");
            final byte[] bGd = "gd".getBytes("ASCII");
            final byte[] bGem = "gem".getBytes("ASCII");
            final byte[] bFgem = "fgem".getBytes("ASCII");
            final byte[] bGemGive = "gem_Give".getBytes("ASCII");
            final byte[] bGemBuy = "gem_Buy".getBytes("ASCII");
            final byte[] bGoldGive = "gold_Give".getBytes("ASCII");
            final byte[] bGoldBuy = "gold_Buy".getBytes("ASCII");
            final byte[] bValueKey = "value".getBytes("ASCII");

            final byte[] bLevel = "level".getBytes("ASCII");
            final byte[] bUserLevel = "userLevel".getBytes("ASCII");
            final byte[] bExp = "exp".getBytes("ASCII");

            // Pass 1: collect candidate xLua TString bases dynamically without lock contention
            final java.util.HashSet<Long> sEnergy = new java.util.HashSet<>();
            final java.util.HashSet<Long> sEnergyVal = new java.util.HashSet<>();
            final java.util.HashSet<Long> sLastEnergy = new java.util.HashSet<>();
            final java.util.HashSet<Long> sMValue = new java.util.HashSet<>();
            final java.util.HashSet<Long> sAnimTo = new java.util.HashSet<>();
            final java.util.HashSet<Long> sPropType = new java.util.HashSet<>();
            final java.util.HashSet<Long> sGold = new java.util.HashSet<>();
            final java.util.HashSet<Long> sGd = new java.util.HashSet<>();
            final java.util.HashSet<Long> sGem = new java.util.HashSet<>();
            final java.util.HashSet<Long> sFgem = new java.util.HashSet<>();
            final java.util.HashSet<Long> sGemGive = new java.util.HashSet<>();
            final java.util.HashSet<Long> sGemBuy = new java.util.HashSet<>();
            final java.util.HashSet<Long> sGoldGive = new java.util.HashSet<>();
            final java.util.HashSet<Long> sGoldBuy = new java.util.HashSet<>();
            final java.util.HashSet<Long> sValueKey = new java.util.HashSet<>();
            final java.util.HashSet<Long> sLevelKey = new java.util.HashSet<>();
            final java.util.HashSet<Long> sExpKey = new java.util.HashSet<>();
            final java.util.concurrent.atomic.AtomicLong foundZeroPtr = new java.util.concurrent.atomic.AtomicLong(0L);

            final int threads = 2;
            final AtomicInteger idx1 = new AtomicInteger(0);
            ExecutorService pool1 = Executors.newFixedThreadPool(threads);
            List<Future<java.util.HashSet<Long>[]>> f1 = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                f1.add(pool1.submit(() -> {
                    Thread.currentThread().setPriority(Thread.NORM_PRIORITY);
                    @SuppressWarnings("unchecked")
                    java.util.HashSet<Long>[] loc = new java.util.HashSet[17];
                    for (int k = 0; k < 17; k++) loc[k] = new java.util.HashSet<>();
                    RandomAccessFile raf = null;
                    try {
                        raf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
                        FileChannel ch = raf.getChannel();
                        byte[] buf = new byte[262144];
                        ByteBuffer bb = ByteBuffer.wrap(buf);
                        while (true) {
                            int idx = idx1.getAndIncrement();
                            if (idx >= ranges.size()) break;
                            long[] r = ranges.get(idx);
                            long off = 0;
                            while (off < r[1]) {
                                int c = (int) Math.min(buf.length, r[1] - off);
                                bb.clear();
                                bb.limit(c);
                                int n;
                                try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                                if (n <= 0) break;
                                int lim = n - 16;
                                for (int i = 24; i < lim; i += 8) {
                                    byte b0 = buf[i];
                                    if (b0 == 'e') {
                                        if (matchCStr(buf, i, n, bEnergy)) {
                                            loc[0].add(r[0] + off + i - 16); loc[0].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bEnergyVal)) {
                                            loc[1].add(r[0] + off + i - 16); loc[1].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bPropType)) {
                                            loc[5].add(r[0] + off + i - 16); loc[5].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bExp)) {
                                            loc[16].add(r[0] + off + i - 16); loc[16].add(r[0] + off + i - 24);
                                        }
                                    } else if (b0 == 'l' && matchCStr(buf, i, n, bLevel)) {
                                        loc[15].add(r[0] + off + i - 16); loc[15].add(r[0] + off + i - 24);
                                    } else if (b0 == 'u' && matchCStr(buf, i, n, bUserLevel)) {
                                        loc[15].add(r[0] + off + i - 16); loc[15].add(r[0] + off + i - 24);
                                    } else if (b0 == 'm' && buf[i + 1] == '_') {
                                        if (matchCStr(buf, i, n, bMValue)) {
                                            loc[3].add(r[0] + off + i - 16); loc[3].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bLastEnergy)) {
                                            loc[2].add(r[0] + off + i - 16); loc[2].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bAnimTo)) {
                                            loc[4].add(r[0] + off + i - 16); loc[4].add(r[0] + off + i - 24);
                                        }
                                    } else if (b0 == 'g') {
                                        if (matchCStr(buf, i, n, bGold)) {
                                            loc[6].add(r[0] + off + i - 16); loc[6].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bGd)) {
                                            loc[7].add(r[0] + off + i - 16); loc[7].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bGem)) {
                                            loc[8].add(r[0] + off + i - 16); loc[8].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bGemGive)) {
                                            loc[10].add(r[0] + off + i - 16); loc[10].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bGemBuy)) {
                                            loc[11].add(r[0] + off + i - 16); loc[11].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bGoldGive)) {
                                            loc[12].add(r[0] + off + i - 16); loc[12].add(r[0] + off + i - 24);
                                        } else if (matchCStr(buf, i, n, bGoldBuy)) {
                                            loc[13].add(r[0] + off + i - 16); loc[13].add(r[0] + off + i - 24);
                                        }
                                    } else if (b0 == 'f' && matchCStr(buf, i, n, bFgem)) {
                                        loc[9].add(r[0] + off + i - 16); loc[9].add(r[0] + off + i - 24);
                                    } else if (b0 == 'v' && matchCStr(buf, i, n, bValueKey)) {
                                        loc[14].add(r[0] + off + i - 16); loc[14].add(r[0] + off + i - 24);
                                    } else if (b0 == '0' && buf[i + 1] == 0) {
                                        if ((buf[i - 12] & 0x0f) == 4 && (buf[i - 9] & 0xff) == 1) {
                                            foundZeroPtr.compareAndSet(0L, r[0] + off + i - 16);
                                        } else if (i >= 24 && (buf[i - 16] & 0x0f) == 4 && (buf[i - 13] & 0xff) == 1) {
                                            foundZeroPtr.compareAndSet(0L, r[0] + off + i - 24);
                                        }
                                    }
                                }
                                off += n;
                            }
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
                    }
                    return loc;
                }));
            }
            for (Future<java.util.HashSet<Long>[]> f : f1) {
                java.util.HashSet<Long>[] loc = f.get();
                sEnergy.addAll(loc[0]); sEnergyVal.addAll(loc[1]); sLastEnergy.addAll(loc[2]);
                sMValue.addAll(loc[3]); sAnimTo.addAll(loc[4]); sPropType.addAll(loc[5]);
                sGold.addAll(loc[6]); sGd.addAll(loc[7]); sGem.addAll(loc[8]); sFgem.addAll(loc[9]);
                sGemGive.addAll(loc[10]); sGemBuy.addAll(loc[11]);
                sGoldGive.addAll(loc[12]); sGoldBuy.addAll(loc[13]); sValueKey.addAll(loc[14]);
                sLevelKey.addAll(loc[15]); sExpKey.addAll(loc[16]);
            }
            pool1.shutdown();
            cachedPtrZero = foundZeroPtr.get();

            // Pass 2: match property cluster + energyValue/generateTime + HUD cells (zero lock contention)
            final AtomicInteger idx2 = new AtomicInteger(0);
            ExecutorService pool2 = Executors.newFixedThreadPool(threads);
            List<Future<AutoHitList>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool2.submit(() -> {
                    Thread.currentThread().setPriority(Thread.NORM_PRIORITY);
                    AutoHitList res = new AutoHitList();
                    RandomAccessFile raf = null;
                    try {
                        raf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
                        FileChannel ch = raf.getChannel();
                        byte[] buf = new byte[262144];
                        ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);
                        while (true) {
                            int idx = idx2.getAndIncrement();
                            if (idx >= ranges.size()) break;
                            long[] r = ranges.get(idx);
                            long off = 0;
                            while (off < r[1]) {
                                int c = (int) Math.min(buf.length, r[1] - off);
                                bb.clear();
                                bb.limit(c);
                                int n;
                                try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                                if (n <= 0) break;
                                int lim = n - 144;
                                for (int i = 0; i <= lim; i += 8) {
                                    int tt = bb.getInt(i + 8);
                                    long kp64 = bb.getLong(i + 16);
                                    long kp32 = bb.getInt(i + 16) & 0xffffffffL;
                                    // Pattern 1: xLua Property TValue[7] array: [Energy, Level, Exp, 0, Gems, 0, Coins]
                                    if (tt == 19 && bb.getInt(i + 24) == 19 && bb.getInt(i + 40) == 19
                                            && bb.getInt(i + 56) == 19 && bb.getInt(i + 72) == 19
                                            && bb.getInt(i + 88) == 19 && bb.getInt(i + 104) == 19
                                            && bb.getLong(i + 48) == 0L && bb.getLong(i + 80) == 0L) {
                                        long en = bb.getLong(i);
                                        long lv = bb.getLong(i + 16);
                                        long gm = bb.getLong(i + 64);
                                        long gd = bb.getLong(i + 96);
                                        if (en >= 0 && en <= 9999999L && lv >= 1 && lv <= 500L
                                                && gm >= 0 && gm <= 99999999L && gd >= 0 && gd <= 99999999L
                                                && (en > 0 || gd > 0 || gm > 0)) {
                                            res.add(r[0] + off + i, TYPE_I64, 1, en, gd, gm, lv);
                                        }
                                    }
                                    // Pattern 1b: xLua level/exp key inside user table cluster
                                    if (tt == 19 && (bb.getInt(i + 24) & 0x0f) == 4) {
                                        if (sLevelKey.contains(kp64) || sLevelKey.contains(kp32)) {
                                            long lvVal = bb.getLong(i);
                                            if (lvVal >= 1 && lvVal <= 500L) {
                                                res.add(r[0] + off + i, TYPE_I64, 30, -1, -1, -1, lvVal);
                                            }
                                        } else if (sExpKey.contains(kp64) || sExpKey.contains(kp32)) {
                                            long exVal = bb.getLong(i);
                                            if (exVal >= 0 && exVal <= 9999999L) {
                                                res.add(r[0] + off + i, TYPE_I64, 31, -1, -1, -1, exVal);
                                            }
                                        }
                                    }
                                    // Pattern 2: energyValue (authoritative live Energy in EnergyModel.m_dbTable) + m_lastEnergy
                                    if (tt == 19 && (bb.getInt(i + 24) & 0x0f) == 4) {
                                        boolean isEvKey = sEnergyVal.contains(kp64) || sEnergyVal.contains(kp32);
                                        boolean isLeKey = sLastEnergy.contains(kp64) || sLastEnergy.contains(kp32);
                                        if (isEvKey) {
                                            long en = bb.getLong(i);
                                            if (en >= 0 && en <= 9999999L) {
                                                res.add(r[0] + off + i, TYPE_I64, 3, en, -1, -1);
                                            }
                                        } else if (isLeKey) {
                                            long en = bb.getLong(i);
                                            if (en >= 0 && en <= 9999999L) {
                                                res.add(r[0] + off + i, TYPE_I64, 2, en, -1, -1);
                                            }
                                        } else if (bb.getInt(i + 40) == 19) {
                                            long ts = bb.getLong(i + 32);
                                            long en = bb.getLong(i);
                                            if (bb.getInt(i + 12) == 2 && en >= 0 && en <= 9999999L
                                                    && ts >= 1500000000L && ts <= 2500000000L) {
                                                res.add(r[0] + off + i, TYPE_I64, 3, en, -1, -1);
                                            }
                                        }
                                    }
                                    // Pattern 2b: Coins (gold/gd) & Gems (gem/fgem) in UserData/SyncData clusters
                                    if (tt == 19 && (bb.getInt(i + 24) & 0x0f) == 4) {
                                        boolean isGoldKey = sGold.contains(kp64) || sGold.contains(kp32);
                                        boolean isGdKey = sGd.contains(kp64) || sGd.contains(kp32);
                                        boolean isGemKey = sGem.contains(kp64) || sGem.contains(kp32);
                                        boolean isFgemKey = sFgem.contains(kp64) || sFgem.contains(kp32);
                                        if (isGoldKey || isGdKey || isGemKey || isFgemKey) {
                                            long val = bb.getLong(i);
                                            if (val >= 0 && val <= 99999999L) {
                                                boolean hasSib = false;
                                                int sj = Math.max(0, i - 256);
                                                int ej = Math.min(n - 32, i + 256);
                                                for (int j = sj; j <= ej; j += 8) {
                                                    if (j == i || (bb.getInt(j + 24) & 0x0f) != 4) continue;
                                                    long jkp64 = bb.getLong(j + 16);
                                                    long jkp32 = bb.getInt(j + 16) & 0xffffffffL;
                                                    if ((isGoldKey || isGdKey) && (sGem.contains(jkp64) || sGem.contains(jkp32) || sFgem.contains(jkp64) || sFgem.contains(jkp32))) {
                                                        hasSib = true; break;
                                                    }
                                                    if ((isGemKey || isFgemKey) && (sGold.contains(jkp64) || sGold.contains(jkp32) || sGd.contains(jkp64) || sGd.contains(jkp32))) {
                                                        hasSib = true; break;
                                                    }
                                                }
                                                if (hasSib) {
                                                    if (isGoldKey) res.add(r[0] + off + i, TYPE_I64, 10, val, val, -1);
                                                    else if (isGdKey) res.add(r[0] + off + i, TYPE_I64, 11, val, val, -1);
                                                    else if (isGemKey) res.add(r[0] + off + i, TYPE_I64, isGemKey && sGold.size() > 0 ? 20 : 21, val, -1, val);
                                                    else res.add(r[0] + off + i, TYPE_I64, 21, val, -1, val);
                                                }
                                            }
                                        }
                                    }
                                    // Pattern 2c: UserModel.m_syncDBTable rows ("gem_Give"/"gem_Buy"/"gold_Give"/"gold_Buy")
                                    if ((tt & 0x0f) == 5 && (bb.getInt(i + 24) & 0x0f) == 4) {
                                        boolean isGmGive = sGemGive.contains(kp64) || sGemGive.contains(kp32);
                                        boolean isGmBuy = sGemBuy.contains(kp64) || sGemBuy.contains(kp32);
                                        boolean isGdGive = sGoldGive.contains(kp64) || sGoldGive.contains(kp32);
                                        boolean isGdBuy = sGoldBuy.contains(kp64) || sGoldBuy.contains(kp32);
                                        if (isGmGive || isGmBuy || isGdGive || isGdBuy) {
                                            long rowTbl = resolveLuaPtr(ranges, bb.getLong(i), bb.getInt(i));
                                            long[] dbRes = readDbRowValueNode(raf, ranges, rowTbl, sValueKey);
                                            if (dbRes != null) {
                                                if (isGmGive) res.add(dbRes[0], TYPE_DB_NODE, 22, -1, -1, dbRes[1]);
                                                else if (isGmBuy) res.add(dbRes[0], TYPE_DB_BUY_NODE, 23, -1, -1, dbRes[1]);
                                                else if (isGdGive) res.add(dbRes[0], TYPE_DB_NODE, 12, -1, dbRes[1], -1);
                                                else res.add(dbRes[0], TYPE_DB_BUY_NODE, 13, -1, dbRes[1], -1);
                                            }
                                        }
                                    }
                                    // Pattern 3: HudPropertyCell ("ePropertyType" == "energy"/"gold"/"gem") m_value & m_iTextAnimationTo
                                    if ((tt == 3 || tt == 19) && (bb.getInt(i + 24) & 0x0f) == 4
                                            && (sMValue.contains(kp64) || sMValue.contains(kp32)
                                                || sAnimTo.contains(kp64) || sAnimTo.contains(kp32))) {
                                        int propKind = 0; // 1=energy, 2=gold, 3=gem
                                        int sj = Math.max(0, i - 512);
                                        int ej = Math.min(n - 32, i + 512);
                                        for (int j = sj; j <= ej; j += 8) {
                                            if ((bb.getInt(j + 8) & 0x0f) == 4 && (bb.getInt(j + 24) & 0x0f) == 4) {
                                                long vp64 = bb.getLong(j);
                                                long vp32 = bb.getInt(j) & 0xffffffffL;
                                                long vkp64 = bb.getLong(j + 16);
                                                long vkp32 = bb.getInt(j + 16) & 0xffffffffL;
                                                if (sPropType.contains(vkp64) || sPropType.contains(vkp32)) {
                                                    if (sEnergy.contains(vp64) || sEnergy.contains(vp32)) { propKind = 1; break; }
                                                    if (sGold.contains(vp64) || sGold.contains(vp32)) { propKind = 2; break; }
                                                    if (sGem.contains(vp64) || sGem.contains(vp32)) { propKind = 3; break; }
                                                }
                                            }
                                        }
                                        if (propKind != 0) {
                                            double val = (tt == 19) ? (double) bb.getLong(i) : bb.getDouble(i);
                                            byte tp = (tt == 19) ? TYPE_I64 : TYPE_DBL;
                                            if (!Double.isNaN(val) && val >= 0 && val <= 99999999.0) {
                                                if (propKind == 1) res.add(r[0] + off + i, tp, 4, val, -1, -1);
                                                else if (propKind == 2) res.add(r[0] + off + i, tp, 14, val, val, -1);
                                                else res.add(r[0] + off + i, tp, 24, val, -1, val);
                                            }
                                        }
                                    }
                                    // Pattern 4: Legacy tt=4 resource struct fallback
                                    if (tt == 4 && bb.getInt(i + 12) == 0
                                            && bb.getInt(i + 24) == 3 && bb.getInt(i + 28) == 0
                                            && bb.getInt(i + 56) == 4 && bb.getInt(i + 60) == 0
                                            && bb.getInt(i + 80) == 16 && bb.getInt(i + 84) == 1
                                            && bb.getInt(i + 136) == 4 && bb.getInt(i + 140) == 0) {
                                        double en = bb.getDouble(i);
                                        double coins = bb.getDouble(i + 48);
                                        double gems = bb.getDouble(i + 128);
                                        if (!Double.isNaN(en) && en >= 0 && en <= 9999999.0
                                                && !Double.isNaN(coins) && coins >= 0 && coins <= 99999999.0
                                                && !Double.isNaN(gems) && gems >= 0 && gems <= 99999999.0) {
                                            res.add(r[0] + off + i, TYPE_DBL, 3, en, coins, gems);
                                        }
                                    }
                                }
                                off += n;
                                Thread.yield();
                            }
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
                    }
                    return res;
                }));
            }

            List<AutoHit> all = new ArrayList<>();
            for (Future<AutoHitList> f : futures) {
                all.addAll(f.get().items);
            }
            pool2.shutdown();

            // Prefer authoritative energyValue (kind=3) + UserModel DB rows (12/13, 22/23) + HUD (14, 24)
            AutoHit authEn = null;
            AutoHit authGold = null;
            AutoHit authGem = null;
            AutoHit statsHit = null;
            double dbGoldGive = -1, dbGoldBuy = -1, dbGemGive = -1, dbGemBuy = -1;
            for (AutoHit h : all) {
                if (h.kind == 3 && authEn == null) authEn = h;
                if (h.kind == 12 && dbGoldGive < 0) dbGoldGive = h.coins;
                if (h.kind == 13 && dbGoldBuy < 0) dbGoldBuy = h.coins;
                if (h.kind == 22 && dbGemGive < 0) dbGemGive = h.gems;
                if (h.kind == 23 && dbGemBuy < 0) dbGemBuy = h.gems;
                if (h.kind == 10 && authGold == null) authGold = h;
                if (h.kind == 20 && authGem == null) authGem = h;
                if (h.kind == 1 && h.coins >= 0 && h.gems >= 0 && statsHit == null) statsHit = h;
            }
            if (authGold == null) {
                for (AutoHit h : all) if (h.kind == 14 || h.kind == 11) { authGold = h; break; }
            }
            if (authGem == null) {
                for (AutoHit h : all) if (h.kind == 24 || h.kind == 21) { authGem = h; break; }
            }
            AutoHit refHit = (authEn != null) ? authEn : (statsHit != null ? statsHit : null);
            long refEn = (refHit != null) ? Math.round(refHit.en) : -1;
            long refGold = (dbGoldGive >= 0) ? Math.round(dbGoldGive + Math.max(0, dbGoldBuy))
                    : ((authGold != null) ? Math.round(authGold.coins)
                    : ((statsHit != null && statsHit.coins >= 0) ? Math.round(statsHit.coins) : -1));
            long refGem = (dbGemGive >= 0) ? Math.round(dbGemGive + Math.max(0, dbGemBuy))
                    : ((authGem != null) ? Math.round(authGem.gems)
                    : ((statsHit != null && statsHit.gems >= 0) ? Math.round(statsHit.gems) : -1));

            java.util.Set<Long> seenEn = new java.util.HashSet<>();
            java.util.Set<Long> seenGd = new java.util.HashSet<>();
            java.util.Set<Long> seenGm = new java.util.HashSet<>();
            java.util.Set<Long> seenLv = new java.util.HashSet<>();
            java.util.Set<Long> seenExp = new java.util.HashSet<>();
            List<AutoHit> enList = new ArrayList<>();
            List<AutoHit> gdList = new ArrayList<>();
            List<AutoHit> gmList = new ArrayList<>();
            List<AutoHit> lvList = new ArrayList<>();
            List<AutoHit> expList = new ArrayList<>();
            long refLv = (statsHit != null && statsHit.lvl >= 1) ? Math.round(statsHit.lvl) : -1;

            for (AutoHit h : all) {
                if (h.kind >= 1 && h.kind <= 4) {
                    if (seenEn.add(h.addr) && (h.kind >= 3 || h.coins >= 0 || refEn < 0 || Math.round(h.en) == refEn)) {
                        enList.add(h);
                    }
                    if (h.kind == 1 && h.coins >= 0) {
                        if (seenGd.add(h.addr + 96)) gdList.add(new AutoHit(h.addr + 96, TYPE_I64, 10, -1, h.coins, -1));
                        if (seenGm.add(h.addr + 64)) gmList.add(new AutoHit(h.addr + 64, TYPE_I64, 20, -1, -1, h.gems));
                        if (h.lvl >= 1 && seenLv.add(h.addr + 16)) lvList.add(new AutoHit(h.addr + 16, TYPE_I64, 30, -1, -1, -1, h.lvl));
                        if (seenExp.add(h.addr + 32)) expList.add(new AutoHit(h.addr + 32, TYPE_I64, 31, -1, -1, -1, 0));
                    }
                } else if (h.kind >= 10 && h.kind <= 14) {
                    if (seenGd.add(h.addr) && (h.kind >= 12 || h.kind == 10 || refGold < 0 || Math.round(h.coins) == refGold)) {
                        gdList.add(h);
                    }
                } else if (h.kind >= 20 && h.kind <= 24) {
                    if (seenGm.add(h.addr) && (h.kind >= 22 || h.kind == 20 || refGem < 0 || Math.round(h.gems) == refGem)) {
                        gmList.add(h);
                    }
                } else if (h.kind == 30) {
                    if (refLv < 0 || Math.round(h.lvl) == refLv) {
                        if (seenLv.add(h.addr)) lvList.add(h);
                        if (refLv < 0 && h.lvl >= 1) refLv = Math.round(h.lvl);
                    }
                } else if (h.kind == 31) {
                    if (seenExp.add(h.addr)) expList.add(h);
                }
            }

            long ms = System.currentTimeMillis() - t0;
            if (enList.isEmpty() && gdList.isEmpty() && gmList.isEmpty() && lvList.isEmpty()) {
                emit("AF|0|" + ms + "|0|0|0|0|0|1|" + getGameMaxLevel());
                return;
            }
            hitCount = enList.size();
            hitAddrs = new long[hitCount];
            hitTypes = new byte[hitCount];
            for (int i = 0; i < hitCount; i++) {
                hitAddrs[i] = enList.get(i).addr;
                hitTypes[i] = enList.get(i).type;
            }
            goldCount = gdList.size();
            goldAddrs = new long[goldCount];
            goldTypes = new byte[goldCount];
            for (int i = 0; i < goldCount; i++) {
                goldAddrs[i] = gdList.get(i).addr;
                goldTypes[i] = gdList.get(i).type;
            }
            gemCount = gmList.size();
            gemAddrs = new long[gemCount];
            gemTypes = new byte[gemCount];
            for (int i = 0; i < gemCount; i++) {
                gemAddrs[i] = gmList.get(i).addr;
                gemTypes[i] = gmList.get(i).type;
            }
            levelCount = lvList.size();
            levelAddrs = new long[levelCount];
            levelTypes = new byte[levelCount];
            for (int i = 0; i < levelCount; i++) {
                levelAddrs[i] = lvList.get(i).addr;
                levelTypes[i] = lvList.get(i).type;
            }
            expCount = expList.size();
            expAddrs = new long[expCount];
            expTypes = new byte[expCount];
            for (int i = 0; i < expCount; i++) {
                expAddrs[i] = expList.get(i).addr;
                expTypes[i] = expList.get(i).type;
            }
            cachedCurLevel = (refLv >= 1) ? (int) refLv : 1;
            String enStr = (refEn >= 0) ? String.valueOf(refEn) : "0";
            String coinsStr = (refGold >= 0) ? String.valueOf(refGold) : "--";
            String gemsStr = (refGem >= 0) ? String.valueOf(refGem) : "--";
            emit("AF|" + hitCount + "|" + ms + "|" + enStr + "|" + coinsStr + "|" + gemsStr + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
        } catch (Throwable t) {
            emit("E|" + t.getMessage());
        }
    }

    private static File rocketHitPrefsFile() {
        File p1 = new File("/data/data/com.rocket.hit/shared_prefs/com.rocket.hit.v2.playerprefs.xml");
        if (p1.exists()) return p1;
        return new File("/data/user/0/com.rocket.hit/shared_prefs/com.rocket.hit.v2.playerprefs.xml");
    }

    private static int readIntPrefFromXml(String xml, String key, int defVal) {
        if (xml == null || key == null) return defVal;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("<int\\s+name=\"" + java.util.regex.Pattern.quote(key) + "\"\\s+value=\"(-?\\d+)\"\\s*/?>")
                    .matcher(xml);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Throwable ignored) {}
        return defVal;
    }

    private static String upsertIntPrefXml(String xml, String key, int val) {
        if (xml == null || xml.trim().isEmpty()) {
            xml = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n</map>\n";
        }
        String entry = "    <int name=\"" + key + "\" value=\"" + val + "\" />";
        String pat = "<int\\s+name=\"" + java.util.regex.Pattern.quote(key) + "\"\\s+value=\"-?\\d+\"\\s*/?>";
        if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
            return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
        }
        int idx = xml.lastIndexOf("</map>");
        if (idx >= 0) {
            return xml.substring(0, idx) + entry + "\n" + xml.substring(idx);
        }
        return xml;
    }

    private static String readFileUtf8(File f) {
        if (f == null || !f.exists()) return "";
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] buf = new byte[(int) Math.min(262144L, Math.max(0L, f.length()))];
            int n = 0;
            while (n < buf.length) {
                int r = fis.read(buf, n, buf.length - n);
                if (r <= 0) break;
                n += r;
            }
            return new String(buf, 0, n, "UTF-8");
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean writeRocketHitPrefsSafe(int setCoins, int setStage) {
        try {
            File f = rocketHitPrefsFile();
            File dir = f.getParentFile();
            if (dir == null) return false;
            if (!dir.exists()) {
                File dataDir = new File("/data/data/com.rocket.hit");
                if (!dataDir.exists()) return false;
                dir.mkdirs();
            }
            String xml = readFileUtf8(f);
            if (setCoins >= 0) {
                xml = upsertIntPrefXml(xml, "OFGAMES_TOTAL_COINS", setCoins);
            }
            if (setStage >= 1) {
                int bossNext = ((setStage + 4) / 5) * 5;
                if (bossNext < setStage) bossNext = setStage + 5;
                xml = upsertIntPrefXml(xml, "OFGAMES_SAVED_NORMAL_LEVEL", setStage);
                xml = upsertIntPrefXml(xml, "OFGAMES_SAVED_BOSS_TARGET_NORMAL_LEVEL", bossNext);
                int curWins = readIntPrefFromXml(xml, "PlayerWins", 0);
                if (curWins < setStage - 1) {
                    xml = upsertIntPrefXml(xml, "PlayerWins", setStage - 1);
                }
            }
            String path = f.getAbsolutePath();
            String pkgDir = "/data/data/com.rocket.hit";
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                fos.write(xml.getBytes("UTF-8"));
            }
            String fixCmd = "UID=$(stat -c %u:%g " + pkgDir + " 2>/dev/null); "
                    + "[ -n \"$UID\" ] && chown $UID " + pkgDir + "/shared_prefs " + path + "; "
                    + "chmod 771 " + pkgDir + "/shared_prefs; chmod 660 " + path;
            Process p = Runtime.getRuntime().exec(new String[] { "sh", "-c", fixCmd });
            p.waitFor();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String upsertPrefXmlAuto(String xml, String key, String valType, double dVal) {
        if (xml == null || xml.trim().isEmpty()) return xml;
        long iv = Math.round(dVal);
        String qKey = java.util.regex.Pattern.quote(key);
        if ("float".equals(valType)) {
            String entry = "    <float name=\"" + key + "\" value=\"" + formatNum(dVal) + "\" />";
            String pat = "<float\\s+name=\"" + qKey + "\"\\s+value=\"[^\"]*\"\\s*/?>";
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if ("long".equals(valType)) {
            String entry = "    <long name=\"" + key + "\" value=\"" + iv + "\" />";
            String pat = "<long\\s+name=\"" + qKey + "\"\\s+value=\"[^\"]*\"\\s*/?>";
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if ("str".equals(valType)) {
            String entry = "<string name=\"" + key + "\">" + iv + "</string>";
            String pat = "<string\\s+name=\"" + qKey + "\"[^>]*>[^<]*</string>";
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry));
            }
        } else {
            return upsertIntPrefXml(xml, key, (int) iv);
        }
        return xml;
    }

    private static int writePrefTargetsSafe(List<PrefTarget> targets, double dVal) {
        if (targets == null || targets.isEmpty()) return 0;
        int okCount = 0;
        String pkgDir = activeGamePkg;
        java.util.Map<File, List<PrefTarget>> byFile = new java.util.LinkedHashMap<>();
        for (PrefTarget pt : targets) {
            if (pt == null || pt.file == null || !pt.file.exists()) continue;
            byFile.computeIfAbsent(pt.file, k -> new ArrayList<>()).add(pt);
        }
        for (java.util.Map.Entry<File, List<PrefTarget>> en : byFile.entrySet()) {
            File f = en.getKey();
            try {
                String content = readFileUtf8(f);
                if (content.isEmpty()) continue;
                String updated = content;
                int hitsInFile = 0;
                for (PrefTarget pt : en.getValue()) {
                    if ("json".equals(pt.valType)) {
                        String pat = "(\"" + java.util.regex.Pattern.quote(pt.keyName) + "\"\\s*:\\s*)(-?[0-9]+(?:\\.[0-9]+)?)";
                        String numTxt = (Math.abs(dVal - Math.round(dVal)) < 0.0001 ? String.valueOf(Math.round(dVal)) : String.valueOf(dVal));
                        String next = updated.replaceAll(pat, "$1" + numTxt);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    } else {
                        String next = upsertPrefXmlAuto(updated, pt.keyName, pt.valType, dVal);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    }
                }
                if (hitsInFile > 0) {
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                        fos.write(updated.getBytes("UTF-8"));
                    }
                    String baseDir = "/data/data/" + pkgDir;
                    if (!new File(baseDir).exists()) baseDir = "/data/user/0/" + pkgDir;
                    String parentDir = f.getParent();
                    String fixCmd = "UID=$(stat -c %u:%g " + baseDir + " 2>/dev/null); "
                            + "[ -n \"$UID\" ] && chown $UID \"" + parentDir + "\" \"" + f.getAbsolutePath() + "\"; "
                            + "chmod 771 \"" + parentDir + "\"; chmod 660 \"" + f.getAbsolutePath() + "\"";
                    Process p = Runtime.getRuntime().exec(new String[] { "sh", "-c", fixCmd });
                    p.waitFor();
                    okCount += hitsInFile;
                }
            } catch (Throwable ignored) {}
        }
        return okCount;
    }

    private static void handleAutoFindRocketHit() {
        long t0 = System.currentTimeMillis();
        String xml = readFileUtf8(rocketHitPrefsFile());
        int coins = readIntPrefFromXml(xml, "OFGAMES_TOTAL_COINS", 0);
        int stage = readIntPrefFromXml(xml, "OFGAMES_SAVED_NORMAL_LEVEL", 1);
        int wins = readIntPrefFromXml(xml, "PlayerWins", 0);
        int rockets = 0;

        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
        File rf = rocketHitPrefsFile();
        if (rf.exists()) {
            prefGoldTargets.add(new PrefTarget(rf, "OFGAMES_TOTAL_COINS", "int", coins));
            prefLevelTargets.add(new PrefTarget(rf, "OFGAMES_SAVED_NORMAL_LEVEL", "int", stage));
            java.util.regex.Matcher rm = java.util.regex.Pattern
                    .compile("<int\\s+name=\"([^\"]+)\"\\s+value=\"(-?\\d+)\"")
                    .matcher(xml);
            while (rm.find()) {
                String kn = rm.group(1);
                String low = kn.toLowerCase(java.util.Locale.US);
                int kv = 0;
                try { kv = Integer.parseInt(rm.group(2)); } catch (Throwable ignored) {}
                if (low.contains("rocket") || low.contains("ammo") || low.contains("missile") || low.contains("bullet") || low.contains("shot")) {
                    if (kv > rockets) rockets = kv;
                    prefGemTargets.add(new PrefTarget(rf, kn, "int", kv));
                } else if (low.contains("max") && (low.contains("level") || low.contains("stage")) && kv >= 10 && kv <= 1000) {
                    dynamicMaxLevelHint = kv;
                } else if ((low.contains("unlocked") && (low.contains("level") || low.contains("stage")))) {
                    prefLevelTargets.add(new PrefTarget(rf, kn, "int", kv));
                }
            }
        }

        goldCount = 0; goldAddrs = new long[0]; goldTypes = new byte[0];
        hitCount = 0; hitAddrs = new long[0]; hitTypes = new byte[0];
        gemCount = 0; gemAddrs = new long[0]; gemTypes = new byte[0];
        levelCount = 0; levelAddrs = new long[0]; levelTypes = new byte[0];

        if (ensureAttached() && (coins >= 1 || stage >= 2 || rockets >= 2)) {
            try {
                final int pid = targetPid;
                List<long[]> ranges = readWritableRanges(pid, false);
                LocalHits coinHits = new LocalHits(256);
                LocalHits stageHits = new LocalHits(256);
                LocalHits rocketHits = new LocalHits(256);
                RandomAccessFile raf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
                FileChannel ch = raf.getChannel();
                byte[] bufArr = new byte[1048576];
                ByteBuffer bb = ByteBuffer.wrap(bufArr).order(ByteOrder.LITTLE_ENDIAN);
                int rBits = Float.floatToRawIntBits((float) rockets);
                for (long[] r : ranges) {
                    long off = 0;
                    while (off < r[1]) {
                        int chunk = (int) Math.min(bufArr.length, r[1] - off);
                        bb.clear(); bb.limit(chunk);
                        int n;
                        try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                        if (n <= 0) break;
                        for (int i = 0; i <= n - 4; i += 4) {
                            int v = bb.getInt(i);
                            if (coins >= 10 && v == coins && coinHits.size < 256) {
                                coinHits.add(r[0] + off + i, TYPE_INT);
                            }
                            if (stage >= 2 && v == stage && stageHits.size < 256) {
                                stageHits.add(r[0] + off + i, TYPE_INT);
                            }
                            if (rockets >= 2 && (v == rockets || v == rBits) && rocketHits.size < 256) {
                                rocketHits.add(r[0] + off + i, v == rockets ? TYPE_INT : TYPE_FLT);
                            }
                        }
                        off += n;
                    }
                }
                raf.close();
                if (coinHits.size > 0 && coinHits.size <= 160) {
                    goldAddrs = java.util.Arrays.copyOf(coinHits.addrs, coinHits.size);
                    goldTypes = java.util.Arrays.copyOf(coinHits.types, coinHits.size);
                    goldCount = coinHits.size;
                }
                if (stageHits.size > 0 && stageHits.size <= 160) {
                    levelAddrs = java.util.Arrays.copyOf(stageHits.addrs, stageHits.size);
                    levelTypes = java.util.Arrays.copyOf(stageHits.types, stageHits.size);
                    levelCount = stageHits.size;
                    hitAddrs = levelAddrs;
                    hitTypes = levelTypes;
                    hitCount = levelCount;
                }
                if (rocketHits.size > 0 && rocketHits.size <= 160) {
                    gemAddrs = java.util.Arrays.copyOf(rocketHits.addrs, rocketHits.size);
                    gemTypes = java.util.Arrays.copyOf(rocketHits.types, rocketHits.size);
                    gemCount = rocketHits.size;
                }
            } catch (Throwable ignored) {}
        }
        cachedCurLevel = Math.max(1, stage);
        long ms = System.currentTimeMillis() - t0;
        emit("AF|" + Math.max(hitCount, levelCount) + "|" + ms + "|" + stage + "|" + coins + "|" + rockets + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void classifyPrefKey(File f, String keyName, String valType, double dv,
            double[] bestVals /* [coins, fuel, gem, lv] */) {
        if (Double.isNaN(dv) || Double.isInfinite(dv) || dv < 0 || dv > 1e12) return;
        String kn = keyName.toLowerCase(java.util.Locale.US);
        if (kn.contains("timestamp") || kn.contains("time") || kn.contains("version") || kn.contains("uuid")
                || kn.contains("width") || kn.contains("height") || kn.contains("mute") || kn.contains("sound")
                || kn.contains("music") || kn.contains("vibra") || kn.contains("consent") || kn.contains("gdpr")
                || kn.contains("firstlaunch") || kn.contains("session") || kn.contains("adcount")) {
            return;
        }
        if ((kn.contains("maxlevel") || kn.contains("max_level") || kn.contains("totallevel")
                || kn.contains("total_level") || kn.contains("maxstage") || kn.contains("totalstage"))
                && dv >= 5 && dv <= 1000) {
            dynamicMaxLevelHint = (int) Math.round(dv);
            return;
        }
        if (kn.contains("coin") || kn.contains("cash") || kn.contains("money") || kn.contains("gold")
                || kn.contains("balance") || kn.contains("dollar") || kn.contains("credit") || kn.contains("currency")) {
            prefGoldTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[0]) bestVals[0] = dv;
        } else if (kn.contains("fuel") || kn.contains("gas") || kn.contains("energy") || kn.contains("surge")
                || kn.contains("power") || kn.contains("stamina") || kn.contains("ammo")
                || kn.contains("life") || kn.contains("lives") || kn.contains("heart") || kn.contains("pins")) {
            prefEnTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[1]) bestVals[1] = dv;
        } else if (kn.contains("boost") || kn.contains("nitro") || kn.contains("gem") || kn.contains("diamond")
                || kn.contains("crystal") || kn.contains("token") || kn.contains("ticket") || kn.contains("rocket")
                || kn.contains("booster") || kn.contains("magnet") || kn.contains("shuffle") || kn.contains("undo") || kn.contains("hole")) {
            prefGemTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[2]) bestVals[2] = dv;
        } else if (kn.contains("level") || kn.contains("stage") || kn.contains("wave") || kn.contains("zone")
                || kn.contains("floor") || kn.contains("rank") || kn.contains("track") || kn.contains("mine")
                || kn.contains("unlockedlevel") || kn.contains("currentlevel")) {
            if (dv >= 1 && dv <= 1000) {
                prefLevelTargets.add(new PrefTarget(f, keyName, valType, dv));
                if (dv > bestVals[3]) bestVals[3] = dv;
            }
        }
    }

    private static void handleAutoFindCc() {
        long t0 = System.currentTimeMillis();
        double[] bestVals = new double[] { -1, -1, -1, -1 }; // coins, energy/fuel, gem/boost, level
        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
        dynamicMaxLevelHint = 0;

        String pkgDir = activeGamePkg;
        if (isCmtMode()) pkgDir = "com.mysterytag.cryptominer";
        else if (isCcMode()) pkgDir = "com.RayGaming.ChaosCruiser";
        else if (isPinJamMode()) pkgDir = "com.pin.jam";
        else if (isDragonDownMode()) pkgDir = "com.game.dragondown";
        else if (isWaveholdMode()) pkgDir = "com.and.aym.wls";
        else if (isCrazyAimMode()) pkgDir = "com.game.crazy.aim";
        else if (isPenguinFrostMode()) pkgDir = "com.penguin.frost.fall.dg";
        else if (isDeepSeaDiverMode()) pkgDir = "com.deep.sea.diver.dg";

        File baseData = new File("/data/data/" + pkgDir);
        if (!baseData.exists()) baseData = new File("/data/user/0/" + pkgDir);

        File prefsDir = new File(baseData, "shared_prefs");
        File[] pFiles = prefsDir.listFiles();
        if (pFiles != null) {
            for (File f : pFiles) {
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (!fn.endsWith(".xml") || fn.contains("gms") || fn.contains("firebase")
                        || fn.contains("applovin") || fn.contains("facebook") || fn.contains("admob")
                        || fn.contains("appsflyer") || fn.contains("unity_notifications")) continue;
                String xml = readFileUtf8(f);
                java.util.regex.Matcher mi = java.util.regex.Pattern
                        .compile("<(int|long|float)\\s+name=\"([^\"]+)\"\\s+value=\"(-?[0-9]+(?:\\.[0-9]+)?)\"")
                        .matcher(xml);
                while (mi.find()) {
                    try {
                        classifyPrefKey(f, mi.group(2), mi.group(1), Double.parseDouble(mi.group(3)), bestVals);
                    } catch (Throwable ignored) {}
                }
                java.util.regex.Matcher ms = java.util.regex.Pattern
                        .compile("<string\\s+name=\"([^\"]+)\"[^>]*>(-?[0-9]+(?:\\.[0-9]+)?)</string>")
                        .matcher(xml);
                while (ms.find()) {
                    try {
                        classifyPrefKey(f, ms.group(1), "str", Double.parseDouble(ms.group(2)), bestVals);
                    } catch (Throwable ignored) {}
                }
            }
        }

        // Also scan JSON/XML/ES3/text save files inside /files/
        File filesDir = new File(baseData, "files");
        File[] fList = filesDir.listFiles();
        if (fList != null) {
            for (File f : fList) {
                if (!f.isFile() || f.length() <= 2 || f.length() > 512L * 1024L) continue;
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (fn.contains("il2cpp") || fn.contains("crash") || fn.contains("installation")
                        || fn.contains("applovin") || fn.contains("firebase")) continue;
                if (!(fn.endsWith(".json") || fn.endsWith(".sav") || fn.endsWith(".dat") || fn.endsWith(".es3") || fn.endsWith(".txt") || fn.endsWith(".xml"))) {
                    continue;
                }
                String raw = readFileUtf8(f);
                java.util.regex.Matcher mj = java.util.regex.Pattern
                        .compile("\"([A-Za-z0-9_.-]{2,48})\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?)")
                        .matcher(raw);
                while (mj.find()) {
                    try {
                        classifyPrefKey(f, mj.group(1), "json", Double.parseDouble(mj.group(2)), bestVals);
                    } catch (Throwable ignored) {}
                }
            }
        }

        int coins = bestVals[0] >= 0 ? (int) Math.round(bestVals[0]) : 0;
        int fuel = bestVals[1] >= 0 ? (int) Math.round(bestVals[1]) : 100;
        int boost = bestVals[2] >= 0 ? (int) Math.round(bestVals[2]) : 0;
        int curLv = bestVals[3] >= 1 ? (int) Math.round(bestVals[3]) : 1;

        goldCount = 0; goldAddrs = new long[0]; goldTypes = new byte[0];
        hitCount = 0; hitAddrs = new long[0]; hitTypes = new byte[0];
        gemCount = 0; gemAddrs = new long[0]; gemTypes = new byte[0];
        levelCount = 0; levelAddrs = new long[0]; levelTypes = new byte[0];

        if (ensureAttached() && (coins >= 2 || (bestVals[1] >= 2) || (bestVals[2] >= 2) || curLv >= 2)) {
            try {
                final int pid = targetPid;
                List<long[]> ranges = readWritableRanges(pid, false);
                LocalHits coinHits = new LocalHits(256);
                LocalHits enHits = new LocalHits(256);
                LocalHits gemHits = new LocalHits(256);
                LocalHits lvHits = new LocalHits(256);
                RandomAccessFile raf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
                FileChannel ch = raf.getChannel();
                byte[] bufArr = new byte[1048576];
                ByteBuffer bb = ByteBuffer.wrap(bufArr).order(ByteOrder.LITTLE_ENDIAN);

                boolean doCoins = coins >= 5;
                boolean doEn = bestVals[1] >= 2;
                boolean doGem = bestVals[2] >= 2;
                boolean doLv = curLv >= 2;

                int cFltBits = Float.floatToRawIntBits((float) coins);
                int eVal = (int) Math.round(bestVals[1]);
                int eFltBits = Float.floatToRawIntBits((float) bestVals[1]);
                int gVal = (int) Math.round(bestVals[2]);
                int gFltBits = Float.floatToRawIntBits((float) bestVals[2]);

                for (long[] r : ranges) {
                    long off = 0;
                    while (off < r[1]) {
                        int chunk = (int) Math.min(bufArr.length, r[1] - off);
                        bb.clear(); bb.limit(chunk);
                        int n;
                        try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                        if (n <= 0) break;
                        for (int i = 0; i <= n - 4; i += 4) {
                            int v = bb.getInt(i);
                            if (doCoins && (v == coins || v == cFltBits) && coinHits.size < 256) {
                                coinHits.add(r[0] + off + i, v == coins ? TYPE_INT : TYPE_FLT);
                            }
                            if (doEn && (v == eVal || v == eFltBits) && enHits.size < 256) {
                                enHits.add(r[0] + off + i, v == eVal ? TYPE_INT : TYPE_FLT);
                            }
                            if (doGem && (v == gVal || v == gFltBits) && gemHits.size < 256) {
                                gemHits.add(r[0] + off + i, v == gVal ? TYPE_INT : TYPE_FLT);
                            }
                            if (doLv && v == curLv && lvHits.size < 256) {
                                lvHits.add(r[0] + off + i, TYPE_INT);
                            }
                        }
                        off += n;
                    }
                }
                raf.close();
                if (coinHits.size > 0 && coinHits.size <= 180) {
                    goldAddrs = java.util.Arrays.copyOf(coinHits.addrs, coinHits.size);
                    goldTypes = java.util.Arrays.copyOf(coinHits.types, coinHits.size);
                    goldCount = coinHits.size;
                }
                if (enHits.size > 0 && enHits.size <= 180) {
                    hitAddrs = java.util.Arrays.copyOf(enHits.addrs, enHits.size);
                    hitTypes = java.util.Arrays.copyOf(enHits.types, enHits.size);
                    hitCount = enHits.size;
                }
                if (gemHits.size > 0 && gemHits.size <= 180) {
                    gemAddrs = java.util.Arrays.copyOf(gemHits.addrs, gemHits.size);
                    gemTypes = java.util.Arrays.copyOf(gemHits.types, gemHits.size);
                    gemCount = gemHits.size;
                }
                if (lvHits.size > 0 && lvHits.size <= 180) {
                    levelAddrs = java.util.Arrays.copyOf(lvHits.addrs, lvHits.size);
                    levelTypes = java.util.Arrays.copyOf(lvHits.types, lvHits.size);
                    levelCount = lvHits.size;
                }
            } catch (Throwable ignored) {}
        }
        cachedCurLevel = curLv;
        long ms = System.currentTimeMillis() - t0;
        emit("AF|" + hitCount + "|" + ms + "|" + fuel + "|" + coins + "|" + boost + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void handleScan(String valStr, String mode, String kind) {
        stopFreeze();
        if (!ensureAttached()) {
            emit("E|" + activeGameLabel() + " is not running");
            return;
        }
        final String sk = (kind == null) ? "ENERGY" : kind.trim().toUpperCase();
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit("E|Invalid number");
            return;
        }
        if (Math.abs(dTarget) < 0.0001) {
            emit("E|Enter non-zero value (>= 1) for Scan");
            return;
        }

        final boolean isXlua = "XLUA".equals(mode);
        final boolean scanInt = "AUTO".equals(mode) || "INT".equals(mode);
        final boolean scanDbl = isXlua || "AUTO".equals(mode) || "DBL".equals(mode);
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;
        final long dTargetBits = Double.doubleToRawLongBits(dTarget);

        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            final List<long[]> ranges = readWritableRanges(pid, isXlua || "DBL".equals(mode));
            if (ranges.isEmpty()) {
                emit("E|No readable game memory (wait 5s in game)");
                return;
            }

            // Use max 2 low-priority threads so BlueStacks 5 game stays lag-free
            final int threads = 2;
            final int step = (scanInt) ? 4 : 8;
            final AtomicInteger nextIdx = new AtomicInteger(0);
            final AtomicInteger globalCap = new AtomicInteger(0);
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            List<Future<LocalHits>> futures = new ArrayList<>();

            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    Thread.currentThread().setPriority(Thread.MIN_PRIORITY);
                    LocalHits lh = new LocalHits(1024);
                    RandomAccessFile raf = null;
                    try {
                        raf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
                        FileChannel ch = raf.getChannel();
                        byte[] bufArr = new byte[1048576];
                        ByteBuffer bb = ByteBuffer.wrap(bufArr).order(ByteOrder.LITTLE_ENDIAN);
                        while (globalCap.get() < MAX_HITS) {
                            int idx = nextIdx.getAndIncrement();
                            if (idx >= ranges.size()) break;
                            long[] r = ranges.get(idx);
                            long off = 0;
                            while (off < r[1] && globalCap.get() < MAX_HITS) {
                                int chunk = (int) Math.min(bufArr.length, r[1] - off);
                                bb.clear();
                                bb.limit(chunk);
                                int n;
                                try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                                if (n <= 0) break;
                                int limit = n - (scanDbl && !scanInt ? 12 : 4);
                                for (int i = 0; i <= limit; i += step) {
                                    int iv = bb.getInt(i);
                                    if (scanInt && isWholeInt && iv == iTarget) {
                                        lh.add(r[0] + off + i, TYPE_INT);
                                        if (globalCap.incrementAndGet() >= MAX_HITS) break;
                                    }
                                    if (scanDbl && (i & 7) == 0 && i + 12 <= n) {
                                        long lv = bb.getLong(i);
                                        int tag = bb.getInt(i + 8);
                                        if (isXlua) {
                                            if ((tag == 3 || tag == 4) && lv == dTargetBits) {
                                                lh.add(r[0] + off + i, TYPE_DBL);
                                                if (globalCap.incrementAndGet() >= MAX_HITS) break;
                                            } else if (isWholeInt && tag == 19 && lv == (long) iTarget) {
                                                lh.add(r[0] + off + i, TYPE_I64);
                                                if (globalCap.incrementAndGet() >= MAX_HITS) break;
                                            }
                                        } else {
                                            if (lv == dTargetBits) {
                                                lh.add(r[0] + off + i, TYPE_DBL);
                                                if (globalCap.incrementAndGet() >= MAX_HITS) break;
                                            } else if (isWholeInt && tag == 19 && lv == (long) iTarget) {
                                                lh.add(r[0] + off + i, TYPE_I64);
                                                if (globalCap.incrementAndGet() >= MAX_HITS) break;
                                            }
                                        }
                                    }
                                }
                                off += n;
                                Thread.yield();
                            }
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
                    }
                    return lh;
                }));
            }

            int total = 0;
            List<LocalHits> doneList = new ArrayList<>();
            for (Future<LocalHits> f : futures) {
                LocalHits lh = f.get();
                doneList.add(lh);
                total += lh.size;
            }
            pool.shutdown();

            long[] outAddrs = new long[total];
            byte[] outTypes = new byte[total];
            int pos = 0;
            for (LocalHits lh : doneList) {
                if (lh.size > 0) {
                    System.arraycopy(lh.addrs, 0, outAddrs, pos, lh.size);
                    System.arraycopy(lh.types, 0, outTypes, pos, lh.size);
                    pos += lh.size;
                }
            }
            if ("GOLD".equals(sk)) {
                goldAddrs = outAddrs; goldTypes = outTypes; goldCount = total;
            } else if ("GEM".equals(sk)) {
                gemAddrs = outAddrs; gemTypes = outTypes; gemCount = total;
            } else {
                hitAddrs = outAddrs; hitTypes = outTypes; hitCount = total;
            }

            long ms = System.currentTimeMillis() - t0;
            emit("R|" + total + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit("E|" + t.getMessage());
        }
    }

    private static void handleRefine(String valStr, String kind) {
        if (!ensureAttached()) {
            emit("E|" + activeGameLabel() + " is not running");
            return;
        }
        String rk = (kind == null) ? "ENERGY" : kind.trim().toUpperCase();
        long[] rAddrs = "GOLD".equals(rk) ? goldAddrs : ("GEM".equals(rk) ? gemAddrs : hitAddrs);
        byte[] rTypes = "GOLD".equals(rk) ? goldTypes : ("GEM".equals(rk) ? gemTypes : hitTypes);
        int rCnt = "GOLD".equals(rk) ? goldCount : ("GEM".equals(rk) ? gemCount : hitCount);
        if (rCnt <= 0) {
            emit("E|Tap 🔍 Scan first");
            return;
        }
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit("E|Invalid number");
            return;
        }
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;

        long t0 = System.currentTimeMillis();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile("/proc/" + targetPid + "/mem", "r");
            FileChannel ch = raf.getChannel();
            byte[] b8 = new byte[8];
            ByteBuffer bb = ByteBuffer.wrap(b8).order(ByteOrder.LITTLE_ENDIAN);

            int keep = 0;
            for (int i = 0; i < rCnt; i++) {
                long addr = rAddrs[i];
                byte tp = rTypes[i];
                int need = (tp == TYPE_DBL || tp == TYPE_I64) ? 8 : 4;
                bb.clear();
                bb.limit(need);
                int n;
                try { n = ch.read(bb, addr); } catch (Throwable ex) { continue; }
                if (n < need) continue;
                bb.flip();
                boolean matched = false;
                if (tp == TYPE_INT && isWholeInt) {
                    matched = (bb.getInt(0) == iTarget);
                } else if (tp == TYPE_I64 && isWholeInt) {
                    matched = (bb.getLong(0) == (long) iTarget);
                } else if (tp == TYPE_DBL) {
                    double dv = bb.getDouble(0);
                    matched = !Double.isNaN(dv) && Math.abs(dv - dTarget) < 0.001;
                }
                if (matched) {
                    rAddrs[keep] = addr;
                    rTypes[keep] = tp;
                    keep++;
                }
            }
            if ("GOLD".equals(rk)) goldCount = keep;
            else if ("GEM".equals(rk)) gemCount = keep;
            else hitCount = keep;
            long ms = System.currentTimeMillis() - t0;
            emit("R|" + keep + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit("E|" + t.getMessage());
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
    }

    private static void handleSetLevel(String valStr) {
        long lvTarget;
        try {
            lvTarget = Math.round(Double.parseDouble(valStr.trim()));
        } catch (Throwable t) {
            emit("E|Invalid level number");
            return;
        }
        int maxCap = getGameMaxLevel();
        if (lvTarget < 1L) {
            emit("E|Level must be at least 1");
            return;
        }
        if (lvTarget > (long) maxCap) {
            emit("LEVEL_CAP|" + lvTarget + "|" + maxCap + "|" + cachedCurLevel);
            return;
        }

        if (isRocketHit()) {
            boolean prefOk = writeRocketHitPrefsSafe(-1, (int) lvTarget);
            int prefExtra = writePrefTargetsSafe(prefLevelTargets, (double) lvTarget);
            int wrote = 0;
            if (ensureAttached() && levelCount > 0) {
                wrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
            }
            if (wrote <= 0 && !prefOk && prefExtra <= 0) {
                emit("E|Open game stage screen & tap ⚡ Auto Sync All");
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit("LV|" + Math.max(wrote, (prefOk || prefExtra > 0) ? 1 : 0) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!isGossipMode()) {
            int prefWrote = writePrefTargetsSafe(prefLevelTargets, (double) lvTarget);
            int memWrote = 0;
            if (ensureAttached() && levelCount > 0) {
                memWrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit("E|Complete 1 level action in game & tap ⚡ Auto Sync All");
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit("LV|" + Math.max(memWrote, prefWrote) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!ensureAttached()) {
            emit("E|Gossip Harbor is not running");
            return;
        }
        if (levelCount <= 0) {
            emit("E|Enter Gossip Harbor board first & tap ⚡ Auto Sync All");
            return;
        }
        int wrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
        if (expCount > 0) {
            writeAddrArray(0.0, expAddrs, expTypes, expCount);
        }
        cachedCurLevel = (int) lvTarget;
        emit("LV|" + wrote + "|" + lvTarget + "|" + maxCap);
    }

    private static void handleBoostAll(String enStr, String goldStr, String gemStr) {
        if (!ensureAttached() && prefGoldTargets.isEmpty() && prefEnTargets.isEmpty() && prefGemTargets.isEmpty()) {
            emit("E|" + activeGameLabel() + " is not running");
            return;
        }
        int okParts = 0;
        if (!isRocketHit()) {
            okParts += tryQuickApply("ENERGY", enStr);
        }
        okParts += tryQuickApply("GOLD", goldStr);
        okParts += tryQuickApply("GEM", gemStr);
        if (okParts <= 0) {
            emit("E|Play 1 action in game & tap ⚡ Auto Sync All");
            return;
        }
        emit("BA|" + okParts + "|" + enStr + "|" + goldStr + "|" + gemStr);
    }

    private static int tryQuickApply(String kind, String valStr) {
        try {
            double dVal = Double.parseDouble(valStr.trim());
            if (isRocketHit()) {
                long iv = Math.max(0L, Math.min("GOLD".equals(kind) ? 99999999L : 9999L, Math.round(dVal)));
                dVal = iv;
                int wrote = 0;
                int cnt = "GOLD".equals(kind) ? goldCount : ("GEM".equals(kind) ? gemCount : levelCount);
                if (targetPid > 0 && cnt > 0) wrote = writeHitsForKind(dVal, kind);
                boolean pOk = "GOLD".equals(kind) && writeRocketHitPrefsSafe((int) iv, -1);
                int xOk = writePrefTargetsSafe("GOLD".equals(kind) ? prefGoldTargets : ("GEM".equals(kind) ? prefGemTargets : prefLevelTargets), dVal);
                return (wrote > 0 || pOk || xOk > 0) ? 1 : 0;
            }
            if (!isGossipMode()) {
                List<PrefTarget> pts = "GOLD".equals(kind) ? prefGoldTargets : ("GEM".equals(kind) ? prefGemTargets : prefEnTargets);
                int pw = writePrefTargetsSafe(pts, dVal);
                int mw = (targetPid > 0) ? writeHitsForKind(dVal, kind) : 0;
                return (pw > 0 || mw > 0) ? 1 : 0;
            }
            int cnt = "GOLD".equals(kind) ? goldCount : ("GEM".equals(kind) ? gemCount : hitCount);
            if (cnt <= 0) return 0;
            if ("GOLD".equals(kind) || "GEM".equals(kind)) refreshCachedNumTStr(Math.round(dVal));
            return writeHitsForKind(dVal, kind) > 0 ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void handleSet(String valStr, boolean force, String kind) {
        String k = (kind == null) ? "ENERGY" : kind.trim().toUpperCase();
        if ("LEVEL".equals(k)) {
            handleSetLevel(valStr);
            return;
        }
        double dVal;
        try {
            dVal = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit("E|Invalid number");
            return;
        }

        if (isRocketHit()) {
            long iv = Math.round(dVal);
            if ("GOLD".equals(k)) {
                iv = Math.max(0L, Math.min(99999999L, iv));
                dVal = iv;
            } else if ("GEM".equals(k)) {
                iv = Math.max(1L, Math.min(9999L, iv));
                dVal = iv;
            } else {
                handleSetLevel(valStr);
                return;
            }
            boolean hasProc = ensureAttached();
            int wrote = 0;
            int cnt = "GOLD".equals(k) ? goldCount : ("GEM".equals(k) ? gemCount : hitCount);
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit("NEED_SYNC|" + cnt);
                    return;
                }
                wrote = writeHitsForKind(dVal, k);
            }
            boolean prefOk = false;
            int extraPrefOk = 0;
            if ("GOLD".equals(k)) {
                prefOk = writeRocketHitPrefsSafe((int) iv, -1);
                if (freezeGoldOn) freezeGoldVal = dVal;
            } else {
                extraPrefOk = writePrefTargetsSafe(prefGemTargets, dVal);
                if (freezeGemOn) freezeGemVal = dVal;
            }
            if (wrote == 0 && !prefOk && extraPrefOk == 0) {
                emit("E|Open Rocket Hit & tap ⚡ Auto Sync All");
                return;
            }
            emit("W|" + Math.max(wrote, (prefOk || extraPrefOk > 0) ? 1 : 0) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!isGossipMode()) {
            List<PrefTarget> pts = "GOLD".equals(k) ? prefGoldTargets : ("GEM".equals(k) ? prefGemTargets : prefEnTargets);
            int prefWrote = writePrefTargetsSafe(pts, dVal);
            boolean hasProc = ensureAttached();
            int cnt = "GOLD".equals(k) ? goldCount : ("GEM".equals(k) ? gemCount : hitCount);
            int memWrote = 0;
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit("NEED_SYNC|" + cnt);
                    return;
                }
                memWrote = writeHitsForKind(dVal, k);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit("E|Play 1 move in " + activeGameLabel() + " & tap ⚡ Auto Sync All");
                return;
            }
            if ("GOLD".equals(k) && freezeGoldOn) freezeGoldVal = dVal;
            else if ("GEM".equals(k) && freezeGemOn) freezeGemVal = dVal;
            else if ("ENERGY".equals(k) && freezeEnOn) freezeEnVal = dVal;
            emit("W|" + Math.max(memWrote, prefWrote) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!ensureAttached()) {
            emit("E|Gossip Harbor is not running");
            return;
        }
        int cnt = "GOLD".equals(k) ? goldCount : ("GEM".equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit("E|Tap Auto Sync All first");
            return;
        }
        if (cnt > 150 && !force) {
            emit("NEED_SYNC|" + cnt);
            return;
        }
        if ("GOLD".equals(k) || "GEM".equals(k)) {
            refreshCachedNumTStr(Math.round(dVal));
        }
        int wrote = writeHitsForKind(dVal, k);
        if ("GOLD".equals(k) && freezeGoldOn) freezeGoldVal = dVal;
        else if ("GEM".equals(k) && freezeGemOn) freezeGemVal = dVal;
        else if ("ENERGY".equals(k) && freezeEnOn) freezeEnVal = dVal;
        emit("W|" + wrote + "|" + formatNum(dVal) + "|" + k);
    }

    private static void handleFreeze(String valStr, boolean on, String kind) {
        String k = (kind == null) ? "ENERGY" : kind.trim().toUpperCase();
        if (!on) {
            if ("GOLD".equals(k)) freezeGoldOn = false;
            else if ("GEM".equals(k)) freezeGemOn = false;
            else if ("SERVE".equals(k)) serveLockOn = false;
            else freezeEnOn = false;
            if (!freezeEnOn && !freezeGoldOn && !freezeGemOn && !serveLockOn) stopFreeze();
            emit("F|0|0|" + k);
            return;
        }
        if (!ensureAttached()) {
            emit("E|" + activeGameLabel() + " is not running");
            return;
        }
        if ("SERVE".equals(k)) {
            if (!isGossipMode()) {
                emit("E|Serve Coin lock is only for Gossip Harbor");
                return;
            }
            long sv = 10000L;
            try { sv = Math.round(Double.parseDouble(valStr.trim())); } catch (Throwable ignored) {}
            sv = Math.max(1L, Math.min(9999999L, sv));
            serveLockVal = sv;
            serveLockOn = true;
            int[] res = applyServeCoinBoost(sv);
            lastServeReapplyMs = System.currentTimeMillis();
            startFreezeThreadIfNeeded();
            emit("F|1|" + sv + "|SERVE|" + (res != null ? res[0] : 0) + "|" + (res != null ? res[2] : 0));
            return;
        }
        int cnt = "GOLD".equals(k) ? goldCount : ("GEM".equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit("E|Tap ⚡ Auto Sync All first");
            return;
        }
        if (cnt > 250) {
            emit("NEED_SYNC|" + cnt);
            return;
        }
        double fv;
        try { fv = Double.parseDouble(valStr.trim()); } catch (Throwable t) { fv = 999.0; }
        if (isRocketHit()) {
            if ("GOLD".equals(k)) fv = Math.max(0.0, Math.min(99999999.0, Math.round(fv)));
            else fv = Math.max(1.0, Math.min(9999.0, Math.round(fv)));
        }
        if (!isScannerGame() && ("GOLD".equals(k) || "GEM".equals(k))) {
            refreshCachedNumTStr(Math.round(fv));
        }
        if ("GOLD".equals(k)) {
            freezeGoldVal = fv;
            freezeGoldOn = true;
        } else if ("GEM".equals(k)) {
            freezeGemVal = fv;
            freezeGemOn = true;
        } else {
            freezeEnVal = fv;
            freezeEnOn = true;
        }
        writeHitsForKind(fv, k);
        startFreezeThreadIfNeeded();
        emit("F|1|" + formatNum(fv) + "|" + k);
    }

    private static void startFreezeThreadIfNeeded() {
        if (freezeThread == null || !freezeThread.isAlive()) {
            freezeThread = new Thread(() -> {
                Thread.currentThread().setPriority(Thread.MIN_PRIORITY);
                while (freezeEnOn || freezeGoldOn || freezeGemOn || serveLockOn) {
                    try {
                        if (targetPid <= 0 || !new File("/proc/" + targetPid + "/mem").exists()) {
                            freezeEnOn = false; freezeGoldOn = false; freezeGemOn = false; serveLockOn = false;
                            break;
                        }
                        if (freezeEnOn) writeHitsForKind(freezeEnVal, "ENERGY");
                        if (freezeGoldOn) writeHitsForKind(freezeGoldVal, "GOLD");
                        if (freezeGemOn) writeHitsForKind(freezeGemVal, "GEM");
                        if (serveLockOn) {
                            long now = System.currentTimeMillis();
                            if (now - lastServeReapplyMs >= 4000L) {
                                lastServeReapplyMs = now;
                                applyServeCoinBoost(serveLockVal);
                            }
                        }
                        Thread.sleep(150);
                    } catch (Throwable ex) {
                        freezeEnOn = false; freezeGoldOn = false; freezeGemOn = false; serveLockOn = false;
                        break;
                    }
                }
            });
            freezeThread.setDaemon(true);
            freezeThread.start();
        }
    }

    private static void stopFreeze() {
        freezeEnOn = false;
        freezeGoldOn = false;
        freezeGemOn = false;
        serveLockOn = false;
        if (freezeThread != null) {
            try { freezeThread.interrupt(); } catch (Throwable ignored) {}
            freezeThread = null;
        }
    }

    private static void handleAutoTap(String sx, String sy, String sw, String sh, String sms) {
        try {
            tapX = Integer.parseInt(sx.trim());
            tapY = Integer.parseInt(sy.trim());
            screenW = Math.max(200, Integer.parseInt(sw.trim()));
            screenH = Math.max(200, Integer.parseInt(sh.trim()));
            tapMs = Math.max(150, Math.min(3000, Integer.parseInt(sms.trim())));
        } catch (Throwable ignored) {}
        autoTapping = true;
        if (tapThread == null || !tapThread.isAlive()) {
            tapThread = new Thread(() -> {
                Thread.currentThread().setPriority(Thread.NORM_PRIORITY);
                Process shProc = null;
                java.io.OutputStream os = null;
                try {
                    shProc = Runtime.getRuntime().exec(new String[] { "sh" });
                    os = shProc.getOutputStream();
                    java.util.Random rng = new java.util.Random();
                    while (autoTapping) {
                        if (isRocketHit()) {
                            int fx = (tapX > 40) ? tapX : (screenW / 2);
                            int fy = (tapY > 80) ? tapY : (int) Math.round(screenH * 0.72);
                            int jx = fx + rng.nextInt(17) - 8;
                            int jy = fy + rng.nextInt(17) - 8;
                            boolean insidePopup = (popR > popL && popB > popT)
                                    && (jx >= popL - 12 && jx <= popR + 12 && jy >= popT - 12 && jy <= popB + 12);
                            if (!insidePopup) {
                                String c = "input tap " + jx + " " + jy + "\n";
                                os.write(c.getBytes("ASCII"));
                                os.flush();
                            }
                            Thread.sleep(Math.max(140, tapMs - 80) + rng.nextInt(120));
                            continue;
                        }
                        if (isCmtMode()) {
                            int fx = (tapX > 40) ? tapX : (screenW / 2);
                            int fy = (tapY > 80) ? tapY : (int) Math.round(screenH * 0.48);
                            int jx = fx + rng.nextInt(15) - 7;
                            int jy = fy + rng.nextInt(15) - 7;
                            boolean insidePopup = (popR > popL && popB > popT)
                                    && (jx >= popL - 12 && jx <= popR + 12 && jy >= popT - 12 && jy <= popB + 12);
                            if (!insidePopup) {
                                String c = "input tap " + jx + " " + jy + "\n";
                                os.write(c.getBytes("ASCII"));
                                os.flush();
                            }
                            Thread.sleep(Math.max(110, tapMs / 2) + rng.nextInt(70));
                            continue;
                        }
                        if (isCcMode()) {
                            int fx = (tapX > 40) ? tapX : (int) Math.round(screenW * 0.78);
                            int fy = (tapY > 80) ? tapY : (int) Math.round(screenH * 0.78);
                            boolean insidePopup = (popR > popL && popB > popT)
                                    && (fx >= popL - 12 && fx <= popR + 12 && fy >= popT - 12 && fy <= popB + 12);
                            if (!insidePopup) {
                                String c = "input swipe " + fx + " " + fy + " " + fx + " " + fy + " 650\n";
                                os.write(c.getBytes("ASCII"));
                                os.flush();
                            }
                            Thread.sleep(720);
                            continue;
                        }
                        boolean didAction = false;
                        List<BoardItem> items = scanBoardItems();
                        if (!items.isEmpty()) {
                            List<OrderInfo> orders = scanActiveOrders();
                            didAction = runSmartBoardCycle(os, items, orders);
                        }
                        if (!didAction && autoTapping) {
                            String c = "input tap " + tapX + " " + tapY + "\n";
                            os.write(c.getBytes("ASCII"));
                            os.flush();
                            Thread.sleep(tapMs);
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    autoTapping = false;
                    if (os != null) try { os.close(); } catch (Throwable ignored) {}
                    if (shProc != null) try { shProc.destroy(); } catch (Throwable ignored) {}
                }
            });
            tapThread.setDaemon(true);
            tapThread.start();
        }
        emit("AT|1|" + tapX + "|" + tapY);
    }

    private static boolean runSmartBoardCycle(java.io.OutputStream os, List<BoardItem> items, List<OrderInfo> orders) {
        try {
            double gw = Math.min(screenW, screenH * 9.0 / 16.0);
            double gh = gw * 16.0 / 9.0;
            double gx0 = (screenW - gw) * 0.5;
            double gy0 = (screenH - gh) * 0.5;
            double bLeft = gx0 + gw * 0.060;
            double bRight = gx0 + gw * 0.940;
            double bTop = gy0 + gh * 0.2744;
            double bBot = gy0 + gh * 0.90875;
            double cellW = (bRight - bLeft) / 7.0;
            double cellH = (bBot - bTop) / 9.0;

            // 1. Count free items on board
            java.util.HashMap<String, Integer> freeCounts = new java.util.HashMap<>();
            for (BoardItem it : items) {
                if (!it.locked && !it.generator) {
                    Integer c = freeCounts.get(it.code);
                    freeCounts.put(it.code, c == null ? 1 : c + 1);
                }
            }

            // 2. Check if any customer order is 100% ready to serve!
            boolean hasReadyOrder = false;
            for (OrderInfo ord : orders) {
                if (ord.reqs.isEmpty()) continue;
                java.util.HashMap<String, Integer> temp = new java.util.HashMap<>(freeCounts);
                boolean allOk = true;
                for (String req : ord.reqs) {
                    Integer av = temp.get(req);
                    if (av != null && av > 0) {
                        temp.put(req, av - 1);
                    } else {
                        allOk = false;
                        break;
                    }
                }
                if (allOk) {
                    hasReadyOrder = true;
                    break;
                }
            }
            if (hasReadyOrder && autoTapping) {
                Thread.sleep(300);
                int sy = (int) Math.round(gy0 + gh * 0.192);
                double[] slotRatios = { 0.32, 0.56, 0.82, 0.18 };
                boolean servedTap = false;
                for (double xr : slotRatios) {
                    if (!autoTapping) break;
                    int sx = (int) Math.round(gx0 + gw * xr);
                    boolean insidePopup = (popR > popL && popB > popT)
                            && (sx >= popL - 12 && sx <= popR + 12 && sy >= popT - 12 && sy <= popB + 12);
                    if (insidePopup) continue;
                    String cmd = "input tap " + sx + " " + sy + "\n";
                    os.write(cmd.getBytes("ASCII"));
                    os.flush();
                    servedTap = true;
                    Thread.sleep(260);
                }
                if (servedTap) {
                    Thread.sleep(450);
                    return true;
                }
            }

            // 3. Build reservation counts (protect items customers already want) & find missing reqs
            java.util.HashMap<String, Integer> reserveCounts = new java.util.HashMap<>();
            List<String> missingReqs = new ArrayList<>();
            java.util.HashMap<String, Integer> availForReq = new java.util.HashMap<>(freeCounts);
            java.util.HashMap<String, Integer> maxNeedLevelByChain = new java.util.HashMap<>();

            for (OrderInfo ord : orders) {
                for (String req : ord.reqs) {
                    Integer rc = reserveCounts.get(req);
                    reserveCounts.put(req, rc == null ? 1 : rc + 1);
                    String ch = chainPrefix(req);
                    int lv = codeLevel(req);
                    Integer curMax = maxNeedLevelByChain.get(ch);
                    if (curMax == null || lv > curMax) maxNeedLevelByChain.put(ch, lv);

                    Integer av = availForReq.get(req);
                    if (av != null && av > 0) {
                        availForReq.put(req, av - 1);
                    } else {
                        missingReqs.add(req);
                    }
                }
            }
            java.util.Collections.sort(missingReqs, (a, b) -> Integer.compare(codeLevel(a), codeLevel(b)));

            // Count how many free copies exist above reserve threshold so we only merge extras
            java.util.HashMap<String, Integer> mergeBudget = new java.util.HashMap<>();
            for (java.util.Map.Entry<String, Integer> e : freeCounts.entrySet()) {
                int res = reserveCounts.containsKey(e.getKey()) ? reserveCounts.get(e.getKey()) : 0;
                mergeBudget.put(e.getKey(), Math.max(0, e.getValue() - res));
            }

            boolean[] used = new boolean[items.size()];
            int merges = 0;

            // Priority 1: Unlock cobwebbed c# items (prioritizing needed chains)
            for (int pass = 0; pass < 2 && autoTapping && merges < 4; pass++) {
                boolean neededOnly = (pass == 0 && !maxNeedLevelByChain.isEmpty());
                for (int i = 0; i < items.size() && autoTapping && merges < 4; i++) {
                    BoardItem a = items.get(i);
                    if (used[i] || a.locked || a.generator) continue;
                    Integer bg = mergeBudget.get(a.code);
                    if (bg == null || bg < 1) continue;
                    if (neededOnly && !maxNeedLevelByChain.containsKey(chainPrefix(a.code))) continue;
                    for (int j = 0; j < items.size(); j++) {
                        if (i == j || used[j]) continue;
                        BoardItem b = items.get(j);
                        if (b.code.equals("c#" + a.code)) {
                            used[i] = true;
                            used[j] = true;
                            mergeBudget.put(a.code, bg - 1);
                            doSwipeCells(os, bLeft, bTop, cellW, cellH, a, b);
                            merges++;
                            Thread.sleep(230);
                            break;
                        }
                    }
                }
            }

            // Priority 2: Merge pairs in needed order chains (1-away direct completions first, then lowest level)
            if (!maxNeedLevelByChain.isEmpty() && merges < 4) {
                java.util.HashSet<String> oneAwayMergeCodes = new java.util.HashSet<>();
                for (String req : missingReqs) {
                    int lv = codeLevel(req);
                    if (lv >= 2) {
                        String pfx = chainPrefix(req);
                        String prevCode = pfx + String.format(java.util.Locale.US, "%02d", lv - 1);
                        oneAwayMergeCodes.add(prevCode);
                    }
                }
                List<int[]> pairs = new ArrayList<>();
                for (int i = 0; i < items.size(); i++) {
                    BoardItem a = items.get(i);
                    if (used[i] || a.locked || a.generator) continue;
                    String ch = chainPrefix(a.code);
                    Integer maxLv = maxNeedLevelByChain.get(ch);
                    if (maxLv == null || codeLevel(a.code) >= maxLv) continue;
                    Integer bg = mergeBudget.get(a.code);
                    if (bg == null || bg < 2) continue;
                    for (int j = i + 1; j < items.size(); j++) {
                        if (used[j]) continue;
                        BoardItem b = items.get(j);
                        if (!b.locked && !b.generator && a.code.equals(b.code)) {
                            int prio = oneAwayMergeCodes.contains(a.code) ? 0 : (10 + codeLevel(a.code));
                            pairs.add(new int[] { i, j, prio });
                            break;
                        }
                    }
                }
                java.util.Collections.sort(pairs, (p1, p2) -> Integer.compare(p1[2], p2[2]));
                for (int[] pr : pairs) {
                    if (!autoTapping || merges >= 4) break;
                    int i = pr[0], j = pr[1];
                    if (used[i] || used[j]) continue;
                    BoardItem a = items.get(i), b = items.get(j);
                    Integer bg = mergeBudget.get(a.code);
                    if (bg == null || bg < 2) continue;
                    used[i] = true;
                    used[j] = true;
                    mergeBudget.put(a.code, bg - 2);
                    doSwipeCells(os, bLeft, bTop, cellW, cellH, a, b);
                    merges++;
                    Thread.sleep(230);
                }
            }

            // Priority 3: Space-clearing fallback merges when board gets crowded or no order matched
            if ((items.size() >= 53 || maxNeedLevelByChain.isEmpty()) && merges < 4) {
                for (int i = 0; i < items.size() && autoTapping && merges < 4; i++) {
                    BoardItem a = items.get(i);
                    if (used[i] || a.locked || a.generator) continue;
                    Integer bg = mergeBudget.get(a.code);
                    if (bg == null || bg < 2) continue;
                    for (int j = i + 1; j < items.size(); j++) {
                        if (used[j]) continue;
                        BoardItem b = items.get(j);
                        if (!b.locked && !b.generator && a.code.equals(b.code)) {
                            used[i] = true;
                            used[j] = true;
                            mergeBudget.put(a.code, bg - 2);
                            doSwipeCells(os, bLeft, bTop, cellW, cellH, a, b);
                            merges++;
                            Thread.sleep(230);
                            break;
                        }
                    }
                }
            }

            // 4. Smart Generator selection: tap generator that produces what customer needs!
            int emptyEst = Math.max(0, 63 - items.size() + merges);
            int taps = emptyEst >= 6 ? 3 : (emptyEst >= 2 ? 2 : 0);
            if (taps > 0 && autoTapping) {
                BoardItem chosenGen = null;
                for (String req : missingReqs) {
                    String wantCh = chainPrefix(req);
                    for (BoardItem it : items) {
                        if (it.generator && !it.locked && it.restCount != 0 && it.spawnPrefixes.contains(wantCh)) {
                            chosenGen = it;
                            break;
                        }
                    }
                    if (chosenGen != null) break;
                }
                int tx = tapX, ty = tapY;
                if (chosenGen != null) {
                    tx = (int) Math.round(bLeft + (chosenGen.col - 0.5) * cellW);
                    ty = (int) Math.round(bTop + (chosenGen.row - 0.5) * cellH);
                }
                for (int t = 0; t < taps && autoTapping; t++) {
                    String cmd = "input tap " + tx + " " + ty + "\n";
                    os.write(cmd.getBytes("ASCII"));
                    os.flush();
                    Thread.sleep(300);
                }
            }
            if (merges == 0 && taps == 0 && autoTapping) {
                Thread.sleep(600);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void doSwipeCells(java.io.OutputStream os, double bLeft, double bTop,
            double cellW, double cellH, BoardItem a, BoardItem b) throws Exception {
        int x1 = (int) Math.round(bLeft + (a.col - 0.5) * cellW);
        int y1 = (int) Math.round(bTop + (a.row - 0.5) * cellH);
        int x2 = (int) Math.round(bLeft + (b.col - 0.5) * cellW);
        int y2 = (int) Math.round(bTop + (b.row - 0.5) * cellH);
        String cmd = "input swipe " + x1 + " " + y1 + " " + x2 + " " + y2 + " 190\n";
        os.write(cmd.getBytes("ASCII"));
        os.flush();
    }

    private static String chainPrefix(String code) {
        if (code == null || code.length() <= 2) return code == null ? "" : code;
        return code.substring(0, code.length() - 2);
    }

    private static int codeLevel(String code) {
        if (code == null || code.length() < 2) return 0;
        try {
            return Integer.parseInt(code.substring(code.length() - 2));
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static List<OrderInfo> scanActiveOrders() {
        List<OrderInfo> out = new ArrayList<>();
        if (cachedOrdersPtr == 0 || cachedBoardRanges == null || targetPid <= 0) return out;
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile("/proc/" + targetPid + "/mem", "r");
            byte[] tb = new byte[48];
            long[] arrHdr = readLuaArrayHeader(raf, cachedBoardRanges, cachedOrdersPtr, tb);
            if (arrHdr == null || arrHdr[1] <= 0 || arrHdr[1] > 16) return out;
            int arrSz = (int) arrHdr[1];
            long ap = arrHdr[0];

            byte[] ab = new byte[arrSz * 16];
            raf.seek(ap);
            if (raf.read(ab, 0, ab.length) < ab.length) return out;
            ByteBuffer abb = ByteBuffer.wrap(ab).order(ByteOrder.LITTLE_ENDIAN);
            byte[] hdr = new byte[64];
            byte[] ordNodes = new byte[32 * 32];
            byte[] subArr = new byte[16 * 16];

            for (int k = 0; k < arrSz; k++) {
                if ((abb.getInt(k * 16 + 8) & 0x0f) != 5) continue;
                long ordTbl = resolveLuaPtr(cachedBoardRanges, abb.getLong(k * 16), abb.getInt(k * 16));
                long[] nh = readLuaNodeHeader(raf, cachedBoardRanges, ordTbl, hdr, 5);
                if (nh == null) continue;
                int need = Math.min(ordNodes.length, (int) nh[1] * 32);
                raf.seek(nh[0]);
                int nr = raf.read(ordNodes, 0, need);
                if (nr < 32) continue;
                ByteBuffer nbb = ByteBuffer.wrap(ordNodes, 0, nr).order(ByteOrder.LITTLE_ENDIAN);

                long reqsTbl = 0;
                int state = 0;
                for (int m = 0; m < nr / 32; m++) {
                    int o = m * 32;
                    if ((nbb.getInt(o + 24) & 0x0f) != 4) continue;
                    long kp64 = nbb.getLong(o + 16), kp32 = nbb.getInt(o + 16) & 0xffffffffL;
                    int vtt = nbb.getInt(o + 8) & 0x0f;
                    if (vtt == 5 && (cSReqs.contains(kp64) || cSReqs.contains(kp32))) {
                        reqsTbl = resolveLuaPtr(cachedBoardRanges, nbb.getLong(o), nbb.getInt(o));
                    } else if (nbb.getInt(o + 8) == 19 && (cSState.contains(kp64) || cSState.contains(kp32))) {
                        state = (int) nbb.getLong(o);
                    }
                }
                if (reqsTbl == 0) continue;
                List<String> reqs = readStringArrayTable(raf, cachedBoardRanges, reqsTbl, hdr, subArr);
                if (!reqs.isEmpty()) out.add(new OrderInfo(state, reqs));
            }
        } catch (Throwable ignored) {
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
        return out;
    }

    private static List<String> readStringArrayTable(RandomAccessFile raf, List<long[]> ranges,
            long tbl, byte[] hdr, byte[] arrBuf) {
        List<String> res = new ArrayList<>();
        try {
            long[] arrHdr = readLuaArrayHeader(raf, ranges, tbl, hdr);
            if (arrHdr == null || arrHdr[1] <= 0 || arrHdr[1] > 12) return res;
            int arrSz = (int) arrHdr[1];
            int need = arrSz * 16;
            raf.seek(arrHdr[0]);
            if (raf.read(arrBuf, 0, need) < need) return res;
            ByteBuffer abb = ByteBuffer.wrap(arrBuf, 0, need).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < arrSz; i++) {
                if ((abb.getInt(i * 16 + 8) & 0x0f) == 4) {
                    long sp = resolveLuaPtr(ranges, abb.getLong(i * 16), abb.getInt(i * 16));
                    String s = readLuaShortString(raf, sp, hdr);
                    if (s != null) res.add(s);
                }
            }
        } catch (Throwable ignored) {}
        return res;
    }

    private static List<BoardItem> scanBoardItems() {
        List<BoardItem> list = new ArrayList<>();
        if (!ensureAttached()) return list;
        RandomAccessFile raf = null;
        try {
            int pid = targetPid;
            raf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
            if (pid != cachedBoardPid || cachedMapItemsPtr == 0 || cachedBoardRanges == null) {
                cachedOrdersPtr = 0;
                cachedMapItemsPtr = locateMapItemsTable(raf, pid);
                cachedBoardPid = pid;
            }
            if (cachedMapItemsPtr == 0) return list;

            list = readItemsFromMapTable(raf, cachedBoardRanges, cachedMapItemsPtr);
            if (list.isEmpty()) {
                cachedMapItemsPtr = 0;
            }
        } catch (Throwable ignored) {
            cachedMapItemsPtr = 0;
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
        return list;
    }

    private static long locateMapItemsTable(RandomAccessFile raf, int pid) throws Exception {
        final List<long[]> ranges = readWritableRanges(pid, true);
        if (ranges.isEmpty()) return 0;
        cachedBoardRanges = ranges;

        final byte[] bMapItems = "m_mapItems".getBytes("ASCII");
        final byte[] bItems = "m_items".getBytes("ASCII");
        final byte[] bEmpty = "m_emptyCount".getBytes("ASCII");
        final byte[] bCode = "m_code".getBytes("ASCII");
        final byte[] bPos = "m_position".getBytes("ASCII");
        final byte[] bX = "m_x".getBytes("ASCII");
        final byte[] bY = "m_y".getBytes("ASCII");
        final byte[] bComp = "m_components".getBytes("ASCII");
        final byte[] bOrders = "m_orders".getBytes("ASCII");
        final byte[] bSlotCount = "m_slotCount".getBytes("ASCII");
        final byte[] bReqs = "m_requirements".getBytes("ASCII");
        final byte[] bState = "m_state".getBytes("ASCII");
        final byte[] bWP = "m_codeWeightPairs".getBytes("ASCII");
        final byte[] bCodeKey = "Code".getBytes("ASCII");
        final byte[] bRest = "m_itemRestNumber".getBytes("ASCII");

        final java.util.Set<Long> sMap = java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());
        final java.util.Set<Long> sItems = java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());
        final java.util.Set<Long> sEmpty = java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());
        final java.util.Set<Long> sOrders = java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());
        final java.util.Set<Long> sSlotCount = java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());
        cSCode = new java.util.HashSet<>();
        cSPos = new java.util.HashSet<>();
        cSX = new java.util.HashSet<>();
        cSY = new java.util.HashSet<>();
        cSComp = new java.util.HashSet<>();
        cSReqs = new java.util.HashSet<>();
        cSState = new java.util.HashSet<>();
        cSWP = new java.util.HashSet<>();
        cSCodeKey = new java.util.HashSet<>();
        cSRest = new java.util.HashSet<>();
        final java.util.Set<Long> synCode = java.util.Collections.synchronizedSet(cSCode);
        final java.util.Set<Long> synPos = java.util.Collections.synchronizedSet(cSPos);
        final java.util.Set<Long> synX = java.util.Collections.synchronizedSet(cSX);
        final java.util.Set<Long> synY = java.util.Collections.synchronizedSet(cSY);
        final java.util.Set<Long> synComp = java.util.Collections.synchronizedSet(cSComp);
        final java.util.Set<Long> synReqs = java.util.Collections.synchronizedSet(cSReqs);
        final java.util.Set<Long> synState = java.util.Collections.synchronizedSet(cSState);
        final java.util.Set<Long> synWP = java.util.Collections.synchronizedSet(cSWP);
        final java.util.Set<Long> synCodeKey = java.util.Collections.synchronizedSet(cSCodeKey);
        final java.util.Set<Long> synRest = java.util.Collections.synchronizedSet(cSRest);

        final int threads = 2;
        final AtomicInteger idx1 = new AtomicInteger(0);
        ExecutorService pool1 = Executors.newFixedThreadPool(threads);
        List<Future<?>> f1 = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            f1.add(pool1.submit(() -> {
                RandomAccessFile localRaf = null;
                try {
                    localRaf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
                    FileChannel ch = localRaf.getChannel();
                    byte[] buf = new byte[1048576];
                    ByteBuffer bb = ByteBuffer.wrap(buf);
                    while (autoTapping) {
                        int idx = idx1.getAndIncrement();
                        if (idx >= ranges.size()) break;
                        long[] r = ranges.get(idx);
                        long off = 0;
                        while (off < r[1] && autoTapping) {
                            int c = (int) Math.min(buf.length, r[1] - off);
                            bb.clear();
                            bb.limit(c);
                            int n;
                            try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                            if (n <= 0) break;
                            int lim = n - 16;
                            for (int i = 24; i < lim; i += 8) {
                                if (buf[i] == 'm' && buf[i + 1] == '_') {
                                    if (matchCStr(buf, i, n, bMapItems)) {
                                        sMap.add(r[0] + off + i - 16);
                                        sMap.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bItems)) {
                                        sItems.add(r[0] + off + i - 16);
                                        sItems.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bEmpty)) {
                                        sEmpty.add(r[0] + off + i - 16);
                                        sEmpty.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bCode)) {
                                        synCode.add(r[0] + off + i - 16);
                                        synCode.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bPos)) {
                                        synPos.add(r[0] + off + i - 16);
                                        synPos.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bX)) {
                                        synX.add(r[0] + off + i - 16);
                                        synX.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bY)) {
                                        synY.add(r[0] + off + i - 16);
                                        synY.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bComp)) {
                                        synComp.add(r[0] + off + i - 16);
                                        synComp.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bOrders)) {
                                        sOrders.add(r[0] + off + i - 16);
                                        sOrders.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bSlotCount)) {
                                        sSlotCount.add(r[0] + off + i - 16);
                                        sSlotCount.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bReqs)) {
                                        synReqs.add(r[0] + off + i - 16);
                                        synReqs.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bState)) {
                                        synState.add(r[0] + off + i - 16);
                                        synState.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bWP)) {
                                        synWP.add(r[0] + off + i - 16);
                                        synWP.add(r[0] + off + i - 24);
                                    } else if (matchCStr(buf, i, n, bRest)) {
                                        synRest.add(r[0] + off + i - 16);
                                        synRest.add(r[0] + off + i - 24);
                                    }
                                } else if (buf[i] == 'C' && matchCStr(buf, i, n, bCodeKey)) {
                                    synCodeKey.add(r[0] + off + i - 16);
                                    synCodeKey.add(r[0] + off + i - 24);
                                }
                            }
                            off += n;
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (localRaf != null) try { localRaf.close(); } catch (Throwable ignored) {}
                }
            }));
        }
        for (Future<?> f : f1) f.get();
        pool1.shutdown();

        if (!autoTapping || sMap.isEmpty() || cSCode.isEmpty() || cSPos.isEmpty() || cSX.isEmpty() || cSY.isEmpty()) {
            return 0;
        }

        final AtomicInteger idx2 = new AtomicInteger(0);
        final java.util.concurrent.atomic.AtomicLong bestTblAtom = new java.util.concurrent.atomic.AtomicLong(0);
        final AtomicInteger bestCountAtom = new AtomicInteger(0);
        final java.util.concurrent.atomic.AtomicLong bestOrdersAtom = new java.util.concurrent.atomic.AtomicLong(0);
        final AtomicInteger bestOrderCountAtom = new AtomicInteger(0);
        ExecutorService pool2 = Executors.newFixedThreadPool(threads);
        List<Future<?>> f2 = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            f2.add(pool2.submit(() -> {
                RandomAccessFile localRaf = null;
                try {
                    localRaf = new RandomAccessFile("/proc/" + pid + "/mem", "r");
                    FileChannel ch = localRaf.getChannel();
                    byte[] buf = new byte[1048576];
                    ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);
                    while (autoTapping && (bestCountAtom.get() < 5 || bestOrdersAtom.get() == 0)) {
                        int idx = idx2.getAndIncrement();
                        if (idx >= ranges.size()) break;
                        long[] r = ranges.get(idx);
                        long off = 0;
                        while (off < r[1] && autoTapping && (bestCountAtom.get() < 5 || bestOrdersAtom.get() == 0)) {
                            int c = (int) Math.min(buf.length, r[1] - off);
                            bb.clear();
                            bb.limit(c);
                            int n;
                            try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                            if (n <= 0) break;
                            int lim = n - 32;
                            for (int i = 0; i <= lim; i += 8) {
                                if ((bb.getInt(i + 8) & 0x0f) != 5 || (bb.getInt(i + 24) & 0x0f) != 4) continue;
                                long kp64 = bb.getLong(i + 16);
                                long kp32 = bb.getInt(i + 16) & 0xffffffffL;
                                if (sMap.contains(kp64) || sMap.contains(kp32)) {
                                    boolean hasItems = false, hasEmpty = false;
                                    int sj = Math.max(0, i - 256);
                                    int ej = Math.min(lim, i + 256);
                                    for (int j = sj; j <= ej; j += 8) {
                                        if ((bb.getInt(j + 24) & 0x0f) != 4) continue;
                                        long jkp64 = bb.getLong(j + 16);
                                        long jkp32 = bb.getInt(j + 16) & 0xffffffffL;
                                        if (sItems.contains(jkp64) || sItems.contains(jkp32)) hasItems = true;
                                        else if (sEmpty.contains(jkp64) || sEmpty.contains(jkp32)) hasEmpty = true;
                                    }
                                    if (!hasItems || !hasEmpty) continue;
                                    long tbl = resolveLuaPtr(ranges, bb.getLong(i), bb.getInt(i));
                                    if (tbl == 0) continue;
                                    List<BoardItem> test = readItemsFromMapTable(localRaf, ranges, tbl);
                                    synchronized (bestTblAtom) {
                                        if (test.size() > bestCountAtom.get()) {
                                            bestCountAtom.set(test.size());
                                            bestTblAtom.set(tbl);
                                        }
                                    }
                                } else if (sOrders.contains(kp64) || sOrders.contains(kp32)) {
                                    boolean hasSlot = false;
                                    int sj = Math.max(0, i - 512);
                                    int ej = Math.min(lim, i + 512);
                                    for (int j = sj; j <= ej; j += 8) {
                                        if ((bb.getInt(j + 24) & 0x0f) != 4) continue;
                                        long jkp64 = bb.getLong(j + 16);
                                        long jkp32 = bb.getInt(j + 16) & 0xffffffffL;
                                        if (sSlotCount.contains(jkp64) || sSlotCount.contains(jkp32)) {
                                            hasSlot = true; break;
                                        }
                                    }
                                    if (!hasSlot) continue;
                                    long ordTbl = resolveLuaPtr(ranges, bb.getLong(i), bb.getInt(i));
                                    if (ordTbl != 0) {
                                        byte[] tb = new byte[48];
                                        long[] arrHdr = readLuaArrayHeader(localRaf, ranges, ordTbl, tb);
                                        if (arrHdr != null) {
                                            int arrSz = (int) arrHdr[1];
                                            if (arrSz > bestOrderCountAtom.get() && arrSz <= 16) {
                                                bestOrderCountAtom.set(arrSz);
                                                bestOrdersAtom.set(ordTbl);
                                            }
                                        }
                                    }
                                }
                                if (bestCountAtom.get() >= 5 && bestOrdersAtom.get() != 0) break;
                            }
                            off += n;
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (localRaf != null) try { localRaf.close(); } catch (Throwable ignored) {}
                }
            }));
        }
        for (Future<?> f : f2) f.get();
        pool2.shutdown();
        cachedOrdersPtr = bestOrdersAtom.get();
        return bestCountAtom.get() >= 2 ? bestTblAtom.get() : 0;
    }

    private static List<BoardItem> readItemsFromMapTable(RandomAccessFile raf, List<long[]> ranges, long mapTbl) {
        List<BoardItem> list = new ArrayList<>();
        try {
            byte[] tb = new byte[48];
            long[] nh = readLuaNodeHeader(raf, ranges, mapTbl, tb, 8);
            if (nh == null) return list;
            int cap = (int) nh[1];
            long np = nh[0];

            byte[] nb = new byte[cap * 32];
            raf.seek(np);
            int nr = raf.read(nb, 0, nb.length);
            if (nr < 32) return list;
            ByteBuffer nbb = ByteBuffer.wrap(nb, 0, nr).order(ByteOrder.LITTLE_ENDIAN);

            boolean[][] seen = new boolean[8][10];
            byte[] small = new byte[64];
            byte[] itemNodes = new byte[32 * 32];
            byte[] posNodes = new byte[32 * 8];

            int slots = nr / 32;
            for (int m = 0; m < slots; m++) {
                int o = m * 32;
                if ((nbb.getInt(o + 24) & 0x0f) != 5 || (nbb.getInt(o + 8) & 0x0f) == 0) continue;
                long itemTbl = resolveLuaPtr(ranges, nbb.getLong(o + 16), nbb.getInt(o + 16));
                if (itemTbl == 0) continue;
                BoardItem it = readSingleItem(raf, ranges, itemTbl, small, itemNodes, posNodes);
                if (it != null && !seen[it.col][it.row]) {
                    seen[it.col][it.row] = true;
                    list.add(it);
                }
            }
        } catch (Throwable ignored) {}
        return list;
    }

    private static BoardItem readSingleItem(RandomAccessFile raf, List<long[]> ranges, long itemTbl,
            byte[] hdr, byte[] itemNodes, byte[] posNodes) {
        try {
            long[] nh = readLuaNodeHeader(raf, ranges, itemTbl, hdr, 5);
            if (nh == null) return null;
            int icap = (int) nh[1];
            long inp = nh[0];

            int need = Math.min(itemNodes.length, icap * 32);
            raf.seek(inp);
            int nr = raf.read(itemNodes, 0, need);
            if (nr < 32) return null;
            ByteBuffer inbb = ByteBuffer.wrap(itemNodes, 0, nr).order(ByteOrder.LITTLE_ENDIAN);

            String code = null;
            long posTbl = 0;
            long compTbl = 0;
            int cnt = nr / 32;
            for (int q = 0; q < cnt; q++) {
                int qo = q * 32;
                if ((inbb.getInt(qo + 24) & 0x0f) != 4) continue;
                long kp64 = inbb.getLong(qo + 16);
                long kp32 = inbb.getInt(qo + 16) & 0xffffffffL;
                int vtt = inbb.getInt(qo + 8) & 0x0f;
                if (vtt == 4 && (cSCode.contains(kp64) || cSCode.contains(kp32))) {
                    long cp = resolveLuaPtr(ranges, inbb.getLong(qo), inbb.getInt(qo));
                    code = readLuaShortString(raf, cp, hdr);
                } else if (vtt == 5 && (cSPos.contains(kp64) || cSPos.contains(kp32))) {
                    posTbl = resolveLuaPtr(ranges, inbb.getLong(qo), inbb.getInt(qo));
                } else if (vtt == 5 && (cSComp.contains(kp64) || cSComp.contains(kp32))) {
                    compTbl = resolveLuaPtr(ranges, inbb.getLong(qo), inbb.getInt(qo));
                }
            }
            if (code == null || posTbl == 0) return null;
            int[] xy = readBoardXY(raf, ranges, posTbl, cSX, cSY, hdr, posNodes);
            if (xy == null) return null;
            boolean locked = code.indexOf('#') >= 0;
            boolean hasComp = false;
            int restCount = -1;
            java.util.HashSet<String> spawns = new java.util.HashSet<>();
            if (compTbl != 0 && hasNonEmptyNodeTable(raf, ranges, compTbl, hdr, posNodes)) {
                hasComp = true;
                restCount = extractGeneratorInfo(raf, ranges, compTbl, hdr, posNodes, spawns);
            }
            return new BoardItem(xy[0], xy[1], code, locked, hasComp, restCount, spawns);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int extractGeneratorInfo(RandomAccessFile raf, List<long[]> ranges, long compTbl,
            byte[] hdr, byte[] nodesBuf, java.util.HashSet<String> spawns) {
        int rest = -1;
        try {
            long[] nh = readLuaNodeHeader(raf, ranges, compTbl, hdr, 4);
            if (nh == null) return rest;
            int cap = (int) nh[1];
            long np = nh[0];
            int need = Math.min(nodesBuf.length, cap * 32);
            raf.seek(np);
            int nr = raf.read(nodesBuf, 0, need);
            if (nr < 32) return rest;
            byte[] compNodes = new byte[32 * 32];
            byte[] wpArr = new byte[12 * 16];
            byte[] wpNodes = new byte[8 * 32];
            ByteBuffer nbb = ByteBuffer.wrap(nodesBuf, 0, nr).order(ByteOrder.LITTLE_ENDIAN);
            for (int m = 0; m < nr / 32; m++) {
                int o = m * 32;
                if ((nbb.getInt(o + 24) & 0x0f) == 0 || (nbb.getInt(o + 8) & 0x0f) != 5) continue;
                long subTbl = resolveLuaPtr(ranges, nbb.getLong(o), nbb.getInt(o));
                long[] snh = readLuaNodeHeader(raf, ranges, subTbl, hdr, 5);
                if (snh == null) continue;
                int sneed = Math.min(compNodes.length, (int) snh[1] * 32);
                raf.seek(snh[0]);
                int snr = raf.read(compNodes, 0, sneed);
                ByteBuffer sbb = ByteBuffer.wrap(compNodes, 0, Math.max(0, snr)).order(ByteOrder.LITTLE_ENDIAN);
                for (int q = 0; q < snr / 32; q++) {
                    int qo = q * 32;
                    if ((sbb.getInt(qo + 24) & 0x0f) != 4) continue;
                    long kp64 = sbb.getLong(qo + 16), kp32 = sbb.getInt(qo + 16) & 0xffffffffL;
                    if (cSRest.contains(kp64) || cSRest.contains(kp32)) {
                        if (sbb.getInt(qo + 8) == 19) rest = (int) sbb.getLong(qo);
                    } else if ((sbb.getInt(qo + 8) & 0x0f) == 5 && (cSWP.contains(kp64) || cSWP.contains(kp32))) {
                        long wpTbl = resolveLuaPtr(ranges, sbb.getLong(qo), sbb.getInt(qo));
                        readWeightPairs(raf, ranges, wpTbl, hdr, wpArr, wpNodes, spawns);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return rest;
    }

    private static void readWeightPairs(RandomAccessFile raf, List<long[]> ranges, long wpTbl,
            byte[] hdr, byte[] arrBuf, byte[] wpNodes, java.util.HashSet<String> spawns) {
        try {
            long[] arrHdr = readLuaArrayHeader(raf, ranges, wpTbl, hdr);
            if (arrHdr == null || arrHdr[1] <= 0) return;
            int arrSz = Math.min(12, (int) arrHdr[1]);
            long ap = arrHdr[0];
            raf.seek(ap);
            int ar = raf.read(arrBuf, 0, arrSz * 16);
            ByteBuffer abb = ByteBuffer.wrap(arrBuf, 0, Math.max(0, ar)).order(ByteOrder.LITTLE_ENDIAN);
            for (int x = 0; x < ar / 16; x++) {
                if ((abb.getInt(x * 16 + 8) & 0x0f) != 5) continue;
                long pt = resolveLuaPtr(ranges, abb.getLong(x * 16), abb.getInt(x * 16));
                long[] pnh = readLuaNodeHeader(raf, ranges, pt, hdr, 3);
                if (pnh == null) continue;
                raf.seek(pnh[0]);
                int pnr = raf.read(wpNodes, 0, Math.min(wpNodes.length, (int) pnh[1] * 32));
                ByteBuffer pbb = ByteBuffer.wrap(wpNodes, 0, Math.max(0, pnr)).order(ByteOrder.LITTLE_ENDIAN);
                for (int k = 0; k < pnr / 32; k++) {
                    int ko = k * 32;
                    if ((pbb.getInt(ko + 24) & 0x0f) == 4 && (pbb.getInt(ko + 8) & 0x0f) == 4) {
                        long mk64 = pbb.getLong(ko + 16), mk32 = pbb.getInt(ko + 16) & 0xffffffffL;
                        if (cSCodeKey.contains(mk64) || cSCodeKey.contains(mk32)) {
                            long cp = resolveLuaPtr(ranges, pbb.getLong(ko), pbb.getInt(ko));
                            String sc = readLuaShortString(raf, cp, hdr);
                            if (sc != null) spawns.add(chainPrefix(sc));
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static boolean hasNonEmptyNodeTable(RandomAccessFile raf, List<long[]> ranges, long tblPtr,
            byte[] hdr, byte[] nodesBuf) {
        try {
            long[] nh = readLuaNodeHeader(raf, ranges, tblPtr, hdr, 4);
            if (nh == null) return false;
            int need = Math.min(nodesBuf.length, (int) nh[1] * 32);
            raf.seek(nh[0]);
            int nr = raf.read(nodesBuf, 0, need);
            ByteBuffer nbb = ByteBuffer.wrap(nodesBuf, 0, Math.max(0, nr)).order(ByteOrder.LITTLE_ENDIAN);
            int cnt = nr / 32;
            for (int m = 0; m < cnt; m++) {
                int o = m * 32;
                if ((nbb.getInt(o + 24) & 0x0f) != 0 && (nbb.getInt(o + 8) & 0x0f) == 5) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static boolean is64BitRanges(List<long[]> ranges) {
        for (long[] r : ranges) {
            if (r[0] + r[1] > 0x100000000L) return true;
        }
        return false;
    }

    private static long[] readLuaNodeHeader(RandomAccessFile raf, List<long[]> ranges, long tblPtr,
            byte[] hdr, int maxLsz) {
        if (tblPtr == 0) return null;
        try {
            raf.seek(tblPtr);
            if (raf.read(hdr, 0, 40) < 24) return null;
            ByteBuffer hbb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN);
            boolean p64 = is64BitRanges(ranges);
            if (p64 && (hdr[8] & 0x0f) == 5) {
                int lsz = hdr[11] & 0xff;
                if (lsz <= maxLsz) {
                    long np = resolveLuaPtr(ranges, hbb.getLong(24), hbb.getInt(24));
                    if (np != 0) return new long[] { np, 1L << lsz };
                }
            }
            if ((hdr[4] & 0x0f) == 5) {
                int lsz = hdr[7] & 0xff;
                if (lsz <= maxLsz) {
                    long np = resolveLuaPtr(ranges, hbb.getLong(16), hbb.getInt(16));
                    if (np != 0) return new long[] { np, 1L << lsz };
                }
            }
            if (!p64 && (hdr[8] & 0x0f) == 5) {
                int lsz = hdr[11] & 0xff;
                if (lsz <= maxLsz) {
                    long np = resolveLuaPtr(ranges, hbb.getLong(24), hbb.getInt(24));
                    if (np != 0) return new long[] { np, 1L << lsz };
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static long[] readLuaArrayHeader(RandomAccessFile raf, List<long[]> ranges, long tblPtr,
            byte[] hdr) {
        if (tblPtr == 0) return null;
        try {
            raf.seek(tblPtr);
            if (raf.read(hdr, 0, 40) < 24) return null;
            ByteBuffer hbb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN);
            boolean p64 = is64BitRanges(ranges);
            if (p64 && (hdr[8] & 0x0f) == 5) {
                int sz = hbb.getInt(12);
                if (sz > 0 && sz <= 256) {
                    long ap = resolveLuaPtr(ranges, hbb.getLong(16), hbb.getInt(16));
                    if (ap != 0) return new long[] { ap, sz };
                }
            }
            if ((hdr[4] & 0x0f) == 5) {
                int sz = hbb.getInt(8);
                if (sz > 0 && sz <= 256) {
                    long ap = resolveLuaPtr(ranges, hbb.getLong(12), hbb.getInt(12));
                    if (ap != 0) return new long[] { ap, sz };
                }
            }
            if (!p64 && (hdr[8] & 0x0f) == 5) {
                int sz = hbb.getInt(12);
                if (sz > 0 && sz <= 256) {
                    long ap = resolveLuaPtr(ranges, hbb.getLong(16), hbb.getInt(16));
                    if (ap != 0) return new long[] { ap, sz };
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static long resolveLuaPtr(List<long[]> ranges, long p64, int p32raw) {
        long p48 = p64 & 0x0000FFFFFFFFFFFFL;
        if (inRanges(ranges, p48)) return p48;
        long p32 = p32raw & 0xffffffffL;
        if (inRanges(ranges, p32)) return p32;
        return 0;
    }

    private static boolean inRanges(List<long[]> ranges, long addr) {
        if (addr < 0x10000L) return false;
        for (long[] r : ranges) {
            if (addr >= r[0] && addr < r[0] + r[1]) return true;
        }
        return false;
    }

    private static String readLuaShortString(RandomAccessFile raf, long ptr, byte[] buf) {
        if (ptr == 0) return null;
        try {
            raf.seek(ptr);
            int nr = raf.read(buf, 0, 48);
            if (nr >= 20 && (buf[4] & 0x0f) == 4) {
                int len = buf[7] & 0xff;
                if (len >= 2 && len <= 18) {
                    String s = extractCodeAscii(buf, 16, Math.min(nr, 16 + len + 1));
                    if (s != null && s.length() == len) return s;
                }
            }
            if (nr >= 26 && (buf[8] & 0x0f) == 4) {
                String s = extractCodeAscii(buf, 24, nr);
                if (s != null) return s;
            }
            return null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String extractCodeAscii(byte[] buf, int start, int nr) {
        int len = 0;
        while (start + len < nr && len < 18) {
            byte b = buf[start + len];
            if (b == 0) break;
            boolean ok = (b >= '0' && b <= '9') || (b >= 'a' && b <= 'z')
                    || (b >= 'A' && b <= 'Z') || b == '_' || b == '#';
            if (!ok) return null;
            len++;
        }
        if (len < 2 || start + len >= nr || buf[start + len] != 0) return null;
        return new String(buf, start, len, java.nio.charset.StandardCharsets.US_ASCII);
    }

    private static int[] readBoardXY(RandomAccessFile raf, List<long[]> ranges, long posTbl,
            java.util.HashSet<Long> sX, java.util.HashSet<Long> sY, byte[] hdr, byte[] nodesBuf) {
        try {
            long[] nh = readLuaNodeHeader(raf, ranges, posTbl, hdr, 4);
            if (nh == null) return null;
            int need = Math.min(nodesBuf.length, (int) nh[1] * 32);
            raf.seek(nh[0]);
            int nr = raf.read(nodesBuf, 0, need);
            if (nr < 64) return null;
            ByteBuffer nbb = ByteBuffer.wrap(nodesBuf, 0, nr).order(ByteOrder.LITTLE_ENDIAN);
            int cnt = nr / 32;
            int cx = -1, cy = -1;
            for (int m = 0; m < cnt; m++) {
                int off = m * 32;
                if ((nbb.getInt(off + 24) & 0x0f) != 4) continue;
                int vtt = nbb.getInt(off + 8);
                int val = -1;
                if (vtt == 19) {
                    val = (int) nbb.getLong(off);
                } else if (vtt == 3) {
                    double d = nbb.getDouble(off);
                    if (!Double.isNaN(d) && Math.abs(d - Math.round(d)) < 0.001) val = (int) Math.round(d);
                } else {
                    continue;
                }
                long kp64 = nbb.getLong(off + 16);
                long kp32 = nbb.getInt(off + 16) & 0xffffffffL;
                if (sX.contains(kp64) || sX.contains(kp32)) cx = val;
                else if (sY.contains(kp64) || sY.contains(kp32)) cy = val;
            }
            if (cx >= 1 && cx <= 7 && cy >= 1 && cy <= 9) return new int[] { cx, cy };
        } catch (Throwable ignored) {}
        return null;
    }

    private static boolean tableContainsKey(RandomAccessFile raf, List<long[]> ranges, long tblPtr,
            java.util.HashSet<Long> keys, byte[] hdr, byte[] nodesBuf) {
        try {
            long[] nh = readLuaNodeHeader(raf, ranges, tblPtr, hdr, 6);
            if (nh == null) return false;
            raf.seek(nh[0]);
            int nr = raf.read(nodesBuf, 0, Math.min(nodesBuf.length, (int) nh[1] * 32));
            if (nr < 32) return false;
            ByteBuffer nbb = ByteBuffer.wrap(nodesBuf, 0, nr).order(ByteOrder.LITTLE_ENDIAN);
            int cnt = nr / 32;
            for (int m = 0; m < cnt; m++) {
                int off = m * 32;
                if ((nbb.getInt(off + 24) & 0x0f) != 4) continue;
                long kp64 = nbb.getLong(off + 16);
                long kp32 = nbb.getInt(off + 16) & 0xffffffffL;
                if (keys.contains(kp64) || keys.contains(kp32)) return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static final class BoardItem {
        final int col, row;
        final String code;
        final boolean locked, generator;
        final int restCount;
        final java.util.HashSet<String> spawnPrefixes;
        BoardItem(int c, int r, String cd, boolean lk, boolean gen, int rest, java.util.HashSet<String> sp) {
            col = c; row = r; code = cd; locked = lk; generator = gen;
            restCount = rest; spawnPrefixes = sp;
        }
    }

    private static final class OrderInfo {
        final int state;
        final List<String> reqs;
        OrderInfo(int st, List<String> r) {
            state = st; reqs = r;
        }
    }

    private static void stopAutoTap() {
        autoTapping = false;
        if (tapThread != null) {
            try { tapThread.interrupt(); } catch (Throwable ignored) {}
            tapThread = null;
        }
    }

    private static long[] readDbRowValueNode(RandomAccessFile raf, List<long[]> ranges, long rowTbl,
            java.util.HashSet<Long> valueKeys) {
        if (rowTbl == 0) return null;
        try {
            byte[] hdr = new byte[48];
            long[] nh = readLuaNodeHeader(raf, ranges, rowTbl, hdr, 5);
            if (nh == null) return null;
            byte[] nb = new byte[(int) nh[1] * 32];
            raf.seek(nh[0]);
            int nr = raf.read(nb, 0, nb.length);
            if (nr < 32) return null;
            ByteBuffer nbb = ByteBuffer.wrap(nb, 0, nr).order(ByteOrder.LITTLE_ENDIAN);
            for (int m = 0; m < nr / 32; m++) {
                int o = m * 32;
                if ((nbb.getInt(o + 24) & 0x0f) != 4) continue;
                long kp64 = nbb.getLong(o + 16), kp32 = nbb.getInt(o + 16) & 0xffffffffL;
                if (!valueKeys.contains(kp64) && !valueKeys.contains(kp32)) continue;
                int vt = nbb.getInt(o + 8);
                long val = -1;
                if ((vt & 0x0f) == 4) {
                    long sp = resolveLuaPtr(ranges, nbb.getLong(o), nbb.getInt(o));
                    String s = readLuaNumString(raf, sp);
                    if (s != null) {
                        try { val = Long.parseLong(s); } catch (Throwable ignored) {}
                    }
                } else if (vt == 19) {
                    val = nbb.getLong(o);
                } else if ((vt & 0x0f) == 3) {
                    val = Math.round(nbb.getDouble(o));
                }
                if (val >= 0 && val <= 999999999L) {
                    return new long[] { nh[0] + o, val };
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static String readLuaNumString(RandomAccessFile raf, long ptr) {
        if (ptr == 0) return null;
        try {
            byte[] b = new byte[48];
            raf.seek(ptr);
            int nr = raf.read(b, 0, 48);
            if (nr >= 18 && (b[4] & 0x0f) == 4) {
                int len = b[7] & 0xff;
                if (len >= 1 && len <= 16 && 16 + len < nr && b[16 + len] == 0) {
                    boolean ok = true;
                    for (int k = 0; k < len; k++) {
                        if (b[16 + k] < '0' || b[16 + k] > '9') { ok = false; break; }
                    }
                    if (ok) return new String(b, 16, len, java.nio.charset.StandardCharsets.US_ASCII);
                }
            }
            if (nr >= 26 && (b[8] & 0x0f) == 4) {
                int len = b[11] & 0xff;
                if (len >= 1 && len <= 16 && 24 + len < nr && b[24 + len] == 0) {
                    boolean ok = true;
                    for (int k = 0; k < len; k++) {
                        if (b[24 + k] < '0' || b[24 + k] > '9') { ok = false; break; }
                    }
                    if (ok) return new String(b, 24, len, java.nio.charset.StandardCharsets.US_ASCII);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static void refreshCachedNumTStr(long val) {
        if (cachedStrVal == val && cachedStrPtr != 0) return;
        cachedStrVal = val;
        cachedStrPtr = 0L;
        if (targetPid <= 0 || val < 0) return;
        try {
            byte[] pat = String.valueOf(val).getBytes("ASCII");
            List<long[]> ranges = readWritableRanges(targetPid, true);
            RandomAccessFile raf = new RandomAccessFile("/proc/" + targetPid + "/mem", "r");
            FileChannel ch = raf.getChannel();
            byte[] buf = new byte[1048576];
            ByteBuffer bb = ByteBuffer.wrap(buf);
            for (long[] r : ranges) {
                long off = 0;
                while (off < r[1]) {
                    int c = (int) Math.min(buf.length, r[1] - off);
                    bb.clear(); bb.limit(c);
                    int n; try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                    if (n <= 0) break;
                    int lim = n - pat.length - 1;
                    for (int i = 24; i < lim; i += 8) {
                        if ((buf[i - 12] & 0x0f) == 4 && (buf[i - 9] & 0xff) == pat.length
                                && matchCStr(buf, i, n, pat)) {
                            cachedStrPtr = r[0] + off + i - 16;
                            raf.close();
                            return;
                        }
                        if ((buf[i - 16] & 0x0f) == 4 && (buf[i - 13] & 0xff) == pat.length
                                && matchCStr(buf, i, n, pat)) {
                            cachedStrPtr = r[0] + off + i - 24;
                            raf.close();
                            return;
                        }
                    }
                    off += n;
                }
            }
            raf.close();
        } catch (Throwable ignored) {}
    }

    private static int writeAllHits(double dVal) {
        return writeHitsForKind(dVal, "ENERGY");
    }

    private static int writeHitsForKind(double dVal, String kind) {
        long[] addrs = "GOLD".equals(kind) ? goldAddrs : ("GEM".equals(kind) ? gemAddrs : ("LEVEL".equals(kind) ? levelAddrs : hitAddrs));
        byte[] types = "GOLD".equals(kind) ? goldTypes : ("GEM".equals(kind) ? gemTypes : ("LEVEL".equals(kind) ? levelTypes : hitTypes));
        int cnt = "GOLD".equals(kind) ? goldCount : ("GEM".equals(kind) ? gemCount : ("LEVEL".equals(kind) ? levelCount : hitCount));
        return writeAddrArray(dVal, addrs, types, cnt);
    }

    private static int writeAddrArray(double dVal, long[] addrs, byte[] types, int cnt) {
        int pid = targetPid;
        if (pid <= 0 || cnt <= 0 || addrs == null || types == null) return 0;
        long lVal = Math.round(dVal);
        int iVal = (int) lVal;
        int wrote = 0;
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile("/proc/" + pid + "/mem", "rw");
            FileChannel ch = raf.getChannel();
            byte[] b4 = new byte[4];
            byte[] b8 = new byte[8];
            byte[] b12 = new byte[12];
            ByteBuffer bb4 = ByteBuffer.wrap(b4).order(ByteOrder.LITTLE_ENDIAN);
            ByteBuffer bb8 = ByteBuffer.wrap(b8).order(ByteOrder.LITTLE_ENDIAN);
            ByteBuffer bb12 = ByteBuffer.wrap(b12).order(ByteOrder.LITTLE_ENDIAN);
            int cap = Math.min(cnt, 1000);
            for (int i = 0; i < cap; i++) {
                long addr = addrs[i];
                byte tp = types[i];
                try {
                    if (tp == TYPE_DB_NODE) {
                        bb12.clear();
                        if (cachedStrVal == lVal && cachedStrPtr != 0) {
                            bb12.putLong(cachedStrPtr);
                            bb12.putInt(68);
                        } else {
                            bb12.putLong(lVal);
                            bb12.putInt(19);
                        }
                        bb12.flip();
                        ch.write(bb12, addr);
                    } else if (tp == TYPE_DB_BUY_NODE) {
                        bb12.clear();
                        if (cachedPtrZero != 0) {
                            bb12.putLong(cachedPtrZero);
                            bb12.putInt(68);
                        } else {
                            bb12.putLong(0L);
                            bb12.putInt(19);
                        }
                        bb12.flip();
                        ch.write(bb12, addr);
                    } else if (tp == TYPE_FLT) {
                        bb4.clear();
                        bb4.putFloat((float) dVal);
                        bb4.flip();
                        ch.write(bb4, addr);
                    } else if (tp == TYPE_DBL) {
                        bb8.clear();
                        bb8.putDouble(dVal);
                        bb8.flip();
                        ch.write(bb8, addr);
                    } else if (tp == TYPE_I64) {
                        bb8.clear();
                        bb8.putLong(lVal);
                        bb8.flip();
                        ch.write(bb8, addr);
                    } else {
                        bb4.clear();
                        bb4.putInt(iVal);
                        bb4.flip();
                        ch.write(bb4, addr);
                    }
                    wrote++;
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
        return wrote;
    }

    private static String buildPreview(String valStr) {
        return "ok";
    }

    private static String formatNum(double v) {
        long r = Math.round(v);
        if (Math.abs(v - r) < 0.0001) return String.valueOf(r);
        return String.valueOf(v);
    }

    private static final class AutoHit {
        final long addr;
        final byte type;
        final int kind;
        final double en, coins, gems, lvl;
        AutoHit(long a, byte tp, int k, double e, double c, double g) {
            this(a, tp, k, e, c, g, -1);
        }
        AutoHit(long a, byte tp, int k, double e, double c, double g, double lv) {
            addr = a; type = tp; kind = k; en = e; coins = c; gems = g; lvl = lv;
        }
    }

    private static void handleServeBoost(String valStr) {
        if (!isGossipMode()) {
            emit("E|Serve Coin boost is only for Gossip Harbor");
            return;
        }
        if (!ensureAttached()) {
            emit("E|" + activeGameLabel() + " is not running");
            return;
        }
        long targetCoins = 10000L;
        try {
            targetCoins = Math.round(Double.parseDouble(valStr.trim()));
        } catch (Throwable ignored) {}
        if (targetCoins < 1L) targetCoins = 1L;
        if (targetCoins > 9999999L) targetCoins = 9999999L;
        if (serveLockOn) serveLockVal = targetCoins;
        int[] res = applyServeCoinBoost(targetCoins);
        if (res == null || (res[0] == 0 && res[1] == 0 && res[2] == 0)) {
            emit("E|Open Gossip Harbor board first, then tap Apply Serve");
            return;
        }
        emit("SERVE_OK|" + res[0] + "|" + res[1] + "|" + res[2] + "|" + targetCoins);
    }

    private static List<long[]> readServeLuaRanges(int pid) throws Exception {
        List<long[]> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/" + pid + "/maps"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.contains(" rw-p ")) continue;
                if (line.contains("/dev/") || line.contains("/system/") || line.contains("/vendor/")
                        || line.contains("dalvik-") || line.contains(".apk") || line.contains(".odex")
                        || line.contains(".art") || line.contains(".ttf") || line.contains("ashmem")
                        || line.contains("kgsl") || line.contains("libmonochrome") || line.contains("[stack")) {
                    continue;
                }
                int sp = line.indexOf(' ');
                int dash = line.indexOf('-');
                if (dash <= 0 || sp <= dash) continue;
                String[] toks = line.trim().split("\\s+", 6);
                boolean isBareAnon = (toks.length < 6 || toks[5].trim().length() == 0);
                boolean isLuaHeap = line.contains("[anon:Mem_")
                        || line.contains("[anon:libc_malloc]")
                        || line.contains("[anon:scudo")
                        || line.contains("[anon:jemalloc")
                        || line.contains("[heap]");
                if (!isBareAnon && !isLuaHeap) continue;
                long a = Long.parseUnsignedLong(line.substring(0, dash), 16);
                long b = Long.parseUnsignedLong(line.substring(dash + 1, sp), 16);
                long sz = b - a;
                if (sz >= 4096L && sz <= 64L * 1024L * 1024L) {
                    out.add(new long[] { a, sz });
                }
            }
        }
        return out;
    }

    private static int addPtrPair(long[] arr, int count, long addr16, long addr24) {
        if (count + 2 <= arr.length) {
            arr[count++] = addr16;
            arr[count++] = addr24;
        }
        return count;
    }

    private static boolean hasPtr(long[] arr, int count, long p64, long p32) {
        for (int i = 0; i < count; i++) {
            long v = arr[i];
            if (v == p64 || v == p32) return true;
        }
        return false;
    }

    private static String readLuaPrintableShortString(RandomAccessFile raf, long ptr, byte[] buf) {
        if (ptr == 0) return null;
        try {
            raf.seek(ptr);
            int nr = raf.read(buf, 0, 64);
            if (nr >= 18 && (buf[4] & 0x0f) == 4) {
                int len = buf[7] & 0xff;
                if (len >= 1 && len <= 44 && 16 + len < nr && buf[16 + len] == 0) {
                    return new String(buf, 16, len, java.nio.charset.StandardCharsets.US_ASCII);
                }
            }
            if (nr >= 26 && (buf[8] & 0x0f) == 4) {
                int len = buf[11] & 0xff;
                if (len >= 1 && len <= 36 && 24 + len < nr && buf[24 + len] == 0) {
                    return new String(buf, 24, len, java.nio.charset.StandardCharsets.US_ASCII);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static int[] applyServeCoinBoost(long targetCoins) {
        if (targetPid <= 0) return null;
        RandomAccessFile raf = null;
        try {
            List<long[]> ranges = readServeLuaRanges(targetPid);
            if (ranges.isEmpty()) return null;
            raf = new RandomAccessFile("/proc/" + targetPid + "/mem", "rw");
            java.nio.channels.FileChannel ch = raf.getChannel();
            byte[] buf = new byte[1048576];
            ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);

            long[] sCodeMap = new long[32]; int nCodeMap = 0;
            long[] sPrice = new long[32]; int nPrice = 0;
            long[] sColl = new long[32]; int nColl = 0;
            long[] sSell = new long[32]; int nSell = 0;
            long gold500Ptr = 0L;

            byte[] bCodeMap = "m_itemCodeConfigMap".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bPrice = "Price".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bColl = "CollectRewards".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bGold500 = "gold-500".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell1 = "SellingPrice".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell2 = "m_sellingPrice".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

            for (long[] r : ranges) {
                long off = 0L;
                while (off < r[1]) {
                    int c = (int) Math.min(buf.length, r[1] - off);
                    bb.clear();
                    bb.limit(c);
                    int n;
                    try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                    if (n <= 0) break;
                    int lim = n - 24;
                    for (int i = 24; i < lim; i += 8) {
                        byte ch0 = buf[i];
                        if (ch0 == 'm') {
                            if (buf[i + 1] == '_') {
                                if (matchCStr(buf, i, n, bCodeMap)) {
                                    nCodeMap = addPtrPair(sCodeMap, nCodeMap, r[0] + off + i - 16, r[0] + off + i - 24);
                                } else if (matchCStr(buf, i, n, bSell2)) {
                                    nSell = addPtrPair(sSell, nSell, r[0] + off + i - 16, r[0] + off + i - 24);
                                }
                            }
                        } else if (ch0 == 'P') {
                            if (matchCStr(buf, i, n, bPrice)) {
                                nPrice = addPtrPair(sPrice, nPrice, r[0] + off + i - 16, r[0] + off + i - 24);
                            }
                        } else if (ch0 == 'C') {
                            if (matchCStr(buf, i, n, bColl)) {
                                nColl = addPtrPair(sColl, nColl, r[0] + off + i - 16, r[0] + off + i - 24);
                            }
                        } else if (ch0 == 'S') {
                            if (matchCStr(buf, i, n, bSell1)) {
                                nSell = addPtrPair(sSell, nSell, r[0] + off + i - 16, r[0] + off + i - 24);
                            }
                        } else if (ch0 == 'g' && gold500Ptr == 0L) {
                            if (matchCStr(buf, i, n, bGold500)) {
                                if ((buf[i - 16 + 4] & 0x0f) == 4 && (buf[i - 16 + 7] & 0xff) == 8) {
                                    gold500Ptr = r[0] + off + i - 16;
                                } else if ((buf[i - 24 + 8] & 0x0f) == 4 && (buf[i - 24 + 11] & 0xff) == 8) {
                                    gold500Ptr = r[0] + off + i - 24;
                                }
                            }
                        }
                    }
                    off += n;
                }
            }

            if (nCodeMap == 0 && nColl == 0 && nSell == 0) return new int[] { 0, 0, 0 };

            int patchedPrices = 0;
            int patchedSell = 0;
            int patchedCoins = 0;
            byte[] hdr = new byte[64];
            byte[] w8 = new byte[8];
            ByteBuffer wb = ByteBuffer.wrap(w8).order(ByteOrder.LITTLE_ENDIAN);
            byte[] itemNodes = new byte[16 * 32];

            for (long[] r : ranges) {
                long off = 0L;
                while (off < r[1]) {
                    int c = (int) Math.min(buf.length, r[1] - off);
                    bb.clear();
                    bb.limit(c);
                    int n;
                    try { n = ch.read(bb, r[0] + off); } catch (Throwable ex) { break; }
                    if (n <= 0) break;
                    int lim = n - 32;
                    for (int i = 0; i <= lim; i += 8) {
                        if ((buf[i + 24] & 0x0f) != 4) continue;
                        int valLo = buf[i + 8] & 0xff;
                        int valType = valLo & 0x0f;
                        if (valType != 5 && valLo != 19) continue;

                        long kp64 = bb.getLong(i + 16);
                        long kp32 = bb.getInt(i + 16) & 0xffffffffL;

                        if (valType == 5 && nCodeMap > 0 && nPrice > 0 && hasPtr(sCodeMap, nCodeMap, kp64, kp32)) {
                            long mapTbl = resolveLuaPtr(ranges, bb.getLong(i), bb.getInt(i));
                            long[] nh = readLuaNodeHeader(raf, ranges, mapTbl, hdr, 12);
                            if (nh == null) continue;
                            byte[] nb = new byte[(int) nh[1] * 32];
                            raf.seek(nh[0]);
                            int nr = raf.read(nb, 0, nb.length);
                            if (nr < 32) continue;
                            ByteBuffer nbb = ByteBuffer.wrap(nb, 0, nr).order(ByteOrder.LITTLE_ENDIAN);
                            for (int m = 0; m < nr / 32; m++) {
                                int mo = m * 32;
                                if ((nbb.getInt(mo + 24) & 0x0f) == 0 || (nbb.getInt(mo + 8) & 0x0f) != 5) continue;
                                long itemCfg = resolveLuaPtr(ranges, nbb.getLong(mo), nbb.getInt(mo));
                                long[] inh = readLuaNodeHeader(raf, ranges, itemCfg, hdr, 8);
                                if (inh == null) continue;
                                int need = Math.min(itemNodes.length, (int) inh[1] * 32);
                                raf.seek(inh[0]);
                                int inr = raf.read(itemNodes, 0, need);
                                if (inr < 32) continue;
                                ByteBuffer ibb = ByteBuffer.wrap(itemNodes, 0, inr).order(ByteOrder.LITTLE_ENDIAN);
                                for (int q = 0; q < inr / 32; q++) {
                                    int qo = q * 32;
                                    if ((ibb.getInt(qo + 24) & 0x0f) != 4) continue;
                                    long pkp64 = ibb.getLong(qo + 16);
                                    long pkp32 = ibb.getInt(qo + 16) & 0xffffffffL;
                                    if (!hasPtr(sPrice, nPrice, pkp64, pkp32)) continue;
                                    int pt = ibb.getInt(qo + 8);
                                    if (pt == 19) {
                                        wb.clear();
                                        wb.putLong(0, targetCoins);
                                        raf.seek(inh[0] + qo);
                                        raf.write(w8, 0, 8);
                                        patchedPrices++;
                                    } else if (pt == 3) {
                                        wb.clear();
                                        wb.putDouble(0, (double) targetCoins);
                                        raf.seek(inh[0] + qo);
                                        raf.write(w8, 0, 8);
                                        patchedPrices++;
                                    }
                                }
                            }
                        } else if (valType == 5 && targetCoins >= 500L && gold500Ptr != 0L
                                && nColl > 0 && hasPtr(sColl, nColl, kp64, kp32)) {
                            long ct = resolveLuaPtr(ranges, bb.getLong(i), bb.getInt(i));
                            long[] ah = readLuaArrayHeader(raf, ranges, ct, hdr);
                            if (ah != null && ah[1] == 1L) {
                                byte[] ab = new byte[16];
                                raf.seek(ah[0]);
                                if (raf.read(ab, 0, 16) == 16) {
                                    ByteBuffer abb = ByteBuffer.wrap(ab).order(ByteOrder.LITTLE_ENDIAN);
                                    if ((abb.getInt(8) & 0x0f) == 4) {
                                        String cur = readLuaPrintableShortString(
                                                raf, resolveLuaPtr(ranges, abb.getLong(0), abb.getInt(0)), hdr);
                                        if (cur != null && cur.startsWith("gold-")) {
                                            wb.clear();
                                            wb.putLong(0, gold500Ptr);
                                            raf.seek(ah[0]);
                                            raf.write(w8, 0, 8);
                                            patchedCoins++;
                                        }
                                    }
                                }
                            }
                        } else if (valLo == 19 && nSell > 0 && bb.getInt(i + 8) == 19
                                && hasPtr(sSell, nSell, kp64, kp32)) {
                            long curSell = bb.getLong(i);
                            if (curSell > 0L && curSell <= 9999999L) {
                                wb.clear();
                                wb.putLong(0, targetCoins);
                                raf.seek(r[0] + off + i);
                                raf.write(w8, 0, 8);
                                patchedSell++;
                            }
                        }
                    }
                    off += n;
                }
            }
            return new int[] { patchedPrices, patchedSell, patchedCoins };
        } catch (Throwable ex) {
            return null;
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
    }

    private static final class AutoHitList {
        final List<AutoHit> items = new ArrayList<>();
        int enCnt = 0, gdCnt = 0, gmCnt = 0, lvCnt = 0;
        void add(long a, byte tp, int k, double e, double c, double g) {
            add(a, tp, k, e, c, g, -1);
        }
        void add(long a, byte tp, int k, double e, double c, double g, double lv) {
            if (k >= 1 && k <= 4) {
                if (k >= 3 || k == 1 || enCnt < 96) {
                    items.add(new AutoHit(a, tp, k, e, c, g, lv));
                    enCnt++;
                }
            } else if (k >= 10 && k <= 14) {
                if (k == 12 || k == 13 || gdCnt < 96) {
                    items.add(new AutoHit(a, tp, k, e, c, g, lv));
                    gdCnt++;
                }
            } else if (k >= 20 && k <= 24) {
                if (k == 22 || k == 23 || gmCnt < 96) {
                    items.add(new AutoHit(a, tp, k, e, c, g, lv));
                    gmCnt++;
                }
            } else if (k == 30 || k == 31) {
                if (lvCnt < 96) {
                    items.add(new AutoHit(a, tp, k, e, c, g, lv));
                    lvCnt++;
                }
            }
        }
    }

    private static final class LocalHits {
        long[] addrs;
        byte[] types;
        int size = 0;

        LocalHits(int cap) {
            addrs = new long[cap];
            types = new byte[cap];
        }

        void add(long addr, byte type) {
            if (size >= addrs.length) {
                int nc = addrs.length * 2;
                long[] na = new long[nc];
                byte[] nt = new byte[nc];
                System.arraycopy(addrs, 0, na, 0, size);
                System.arraycopy(types, 0, nt, 0, size);
                addrs = na;
                types = nt;
            }
            addrs[size] = addr;
            types[size] = type;
            size++;
        }
    }
}
