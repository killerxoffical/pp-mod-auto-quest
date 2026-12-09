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
    private static volatile String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{112,89,38,7,-6,-62,-71,-111,125,76,34,30}, 23);
    private static volatile String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{72,37,4,-90,-54,-93,-105,99,70,37,0,-19,-6,-51,-13,-101,116,73,42,17,-25,-34,-76,-122,113,93,35}, 43);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-50,-42,-114,-99,102,84,33,68,-32,-54,-92,-125,-108,62,91,61,18,-10,-36,-68}, 139));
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
            BufferedReader in = new BufferedReader(new InputStreamReader(inStream, com.pp.gossiphub.Guard.d(new byte[]{117,107,24,80,-92}, 32)));
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) continue;
                String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-13,-78}, 175), -1);
                String cmd = parts[0];
                if (com.pp.gossiphub.Guard.d(new byte[]{16,53,54,-54}, 65).equals(cmd)) {
                    stopFreeze();
                    stopAutoTap();
                    break;
                } else if (com.pp.gossiphub.Guard.d(new byte[]{116,3,49,-61,-30,-113,-92}, 39).equals(cmd) && parts.length >= 3) {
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
                } else if (com.pp.gossiphub.Guard.d(new byte[]{11,61,-36,-26,-123,-83}, 74).equals(cmd)) {
                    handleAttach();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{41,-46,-14,-118,-69,69,107,15,36}, 104).equals(cmd)) {
                    handleAutoFind();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-7,-113,-70,77,115}, 171).equals(cmd)) {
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
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-122,-112,89,111,26,45,-45}, 205));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{53,-58,-27,-115}, 102).equals(cmd) && parts.length >= 3) {
                    String skind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{100,14,26,44,-38,-27}, 33);
                    handleScan(parts[1], parts[2], skind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{100,16,50,-38,-4,-108}, 54).equals(cmd) && parts.length >= 2) {
                    String rkind = parts.length >= 3 ? parts[2] : com.pp.gossiphub.Guard.d(new byte[]{-3,-103,-77,71,115,10}, 184);
                    handleRefine(parts[1], rkind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{69,112,0}, 22).equals(cmd) && parts.length >= 2) {
                    boolean force = parts.length >= 3 && "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-127,-83,71,115,7,6}, 196);
                    handleSet(parts[1], force, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-103,-84,92,120,10,32,-46,-26,-114}, 202).equals(cmd) && parts.length >= 2) {
                    handleSetLevel(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-38,-8,-103,-90,64,108,19,61,-36}, 152).equals(cmd) && parts.length >= 4) {
                    handleBoostAll(parts[1], parts[2], parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{120,15,59,-34,-30,-103,-89,75,108,17,53}, 43).equals(cmd) && parts.length >= 2) {
                    handleServeBoost(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-104,-81,93,119,20,54,-64,-31,-121}, 203).equals(cmd) && parts.length >= 2) {
                    try {
                        int ms = Integer.parseInt(parts[1].trim());
                        tapMs = Math.max(150, Math.min(1200, ms));
                        emit(com.pp.gossiphub.Guard.d(new byte[]{-50,-20,-97,-122}, 157) + tapMs);
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-2,-123,-77,80,110,22}, 184).equals(cmd) && parts.length >= 3) {
                    boolean on = "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{99,11,33,-47,-27,-104}, 38);
                    handleFreeze(parts[1], on, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-11,-117,-77,87,113}, 165).equals(cmd) && parts.length >= 5) {
                    try {
                        popL = Integer.parseInt(parts[1].trim());
                        popT = Integer.parseInt(parts[2].trim());
                        popR = Integer.parseInt(parts[3].trim());
                        popB = Integer.parseInt(parts[4].trim());
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{13,62,-34,-26,-100,-90,86}, 76).equals(cmd) && parts.length >= 6) {
                    handleAutoTap(parts[1], parts[2], parts[3], parts[4], parts[5]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{123,12,44,-40,-30,-108,-92}, 58).equals(cmd) && parts.length >= 4) {
                    handleAutoTap(parts[1], parts[2], com.pp.gossiphub.Guard.d(new byte[]{111,69,-92}, 86), com.pp.gossiphub.Guard.d(new byte[]{-121,-29,-60,35}, 182), parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-109,-117,-79,77,99,26,47,-51,-9,-125,-73,69}, 192).equals(cmd)) {
                    stopAutoTap();
                    emit(com.pp.gossiphub.Guard.d(new byte[]{27,45,-28,-121}, 90));
                } else {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{31,5,-51,-39,-67,-101,123,68,60,81,-13,-64,-93,-128,109,69,46}, 90));
                }
            }
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{54,-18}, 115) + t.getMessage());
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
            return new String(b, 0, end, com.pp.gossiphub.Guard.d(new byte[]{25,63,-52,-124,-16}, 76)).trim();
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    private static boolean isRocketHit() {
        return com.pp.gossiphub.Guard.d(new byte[]{-69,-121,100,77,32,16,-21,-53,-75}, 201).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{43,8,-21,-117,-74,-116,97,74,37,43,80,-11,-43,-81}, 72).equals(activeGamePkg);
    }

    private static boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-37,-65,-105,122,71,48,0,-28,-39,-68,-117,127}, 184).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{24,-11,-44,-10,-91,119,76,19,18,-1,-40,-66,-120,32,110,36,10,-27,-38,-117,-107,115,76,55,6,-16}, 123).equals(activeGamePkg);
    }

    private static boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{39,17,-5,-47,-76,-80,-109,116,82,62,8}, 68).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-94,-105,126,88,46,24,-16,-36,-90,-127,43,71,49,27,-15,-44,-48,-77,-108,114,94,40}, 83).equals(activeGamePkg);
    }

    private static boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-30,-40,-66,-123,111,64}, 146).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{53,26,-7,-99,-94,-104,126,1,36,12,-31}, 86).equals(activeGamePkg);
    }

    private static boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{18,-5,-64,-95,-104,96,71,47,31,-18,-60,-72}, 117).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{63,20,-9,-105,-75,-110,100,82,49,20,-13,-36,-75,-100,32,74,35,24,-7,-64,-72,-113,103,87,38,12,-16}, 92).equals(activeGamePkg);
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
        if (isGossipMode()) return 200;
        return 150;
    }

    private static String activeGameLabel() {
        if (isRocketHit()) return com.pp.gossiphub.Guard.d(new byte[]{-25,-69,-112,121,84,36,79,-58,-60,-72}, 181);
        if (isCcMode()) return com.pp.gossiphub.Guard.d(new byte[]{94,84,58,21,-22,-104,-108,-124,96,93,32,23,-29}, 29);
        if (isCmtMode()) return com.pp.gossiphub.Guard.d(new byte[]{14,30,-14,-38,-67,-121,39,107,44,10,-26,-48,-31,-76,-122,125,82,51,21}, 77);
        if (isPinJamMode()) return com.pp.gossiphub.Guard.d(new byte[]{-19,-75,-107,58,115,57,26}, 189);
        if (isGossipMode()) return com.pp.gossiphub.Guard.d(new byte[]{57,-14,-49,-88,-109,105,24,31,23,-25,-42,-68,-128}, 126);
        return activeGameId.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-111,-108,121,86}, 214) : activeGameId;
    }

    private static boolean findTargetProcess() {
        File procDir = new File(com.pp.gossiphub.Guard.d(new byte[]{-71,-59,-90,-100,113}, 150));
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
            File cmdFile = new File(e, com.pp.gossiphub.Guard.d(new byte[]{58,21,-13,-38,-68,-102,118}, 89));
            if (!cmdFile.exists()) continue;
            String cmd = readCmdline(cmdFile);
            if (singleProc) {
                if (activeGamePkg.equals(cmd)
                        || (isRocketHit() && com.pp.gossiphub.Guard.d(new byte[]{5,-22,-55,-19,-112,110,67,84,59,9,-78,-45,-77,-115}, 102).equals(cmd))
                        || (isCcMode() && com.pp.gossiphub.Guard.d(new byte[]{19,-32,-61,-29,-66,106,83,14,9,-22,-49,-85,-125,45,97,41,1,16,-19,-2,-82,-114,115,74,61,5}, 112).equals(cmd))
                        || (isCmtMode() && com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-97,104,67,59,11,-1,-43,-65,-117,110,6,36,20,-4,-44,-73,-115,108,73,81,59,15}, 118).equals(cmd))
                        || (isPinJamMode() && com.pp.gossiphub.Guard.d(new byte[]{43,8,-21,-117,-76,-118,108,15,42,62,19}, 72).equals(cmd))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                }
            } else {
                if (com.pp.gossiphub.Guard.d(new byte[]{-16,-35,-68,-34,98,75,63,11,-18,-51,-88,-123,98,85,107,3,-20,-47,-78,-119,-113,118,92,46,25,-11,-53,-30,-80,119,88,49}, 147).equals(cmd)
                        || (cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{30,-9,-60,-91,-100,100,91,51,3,-14,-64,-68}, 121)) && cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{35,127,54,27,-16}, 25)))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{69,42,9,-83,-49,-92,-110,-104,123,90,61,22,-1,-54,-10,-112,121,70,39,26,-30,-39,-79,-99,108,66,62}, 38).equals(cmd) || cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{11,-28,-39,-70,-127,119,78,36,22,-31,-51,-77}, 108))) {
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{87,77}, 18) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-65,-41,-82,-36,117,85,45,88,-27,-61,-69,-102,122,92,54}, 159));
                return;
            }
            if (singleProc || targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{14,20,19,-4,-43}, 52)) || attempt == 4) {
                break;
            }
            try { Thread.sleep(350); } catch (InterruptedException ignored) { break; }
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{61,-16}, 109) + targetPid + "|" + targetProcName);
    }

    private static boolean ensureAttached() {
        if (isScannerGame()) {
            if (targetPid > 0 && new File(com.pp.gossiphub.Guard.d(new byte[]{-80,-50,-81,-109,120,21}, 159) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{58,89,50,2,-30}, 21)).exists()) {
                return true;
            }
        } else if (targetPid > 0 && targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-108,-118,-115,102,79}, 174)) && new File(com.pp.gossiphub.Guard.d(new byte[]{-119,-75,-106,108,65,110}, 166) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-89,-54,-89,-107,119}, 136)).exists()) {
            return true;
        }
        int prevPid = targetPid;
        boolean ok = findTargetProcess();
        if (ok && targetPid != prevPid) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{102,41}, 54) + targetPid + "|" + targetProcName);
        }
        return ok;
    }

    private static List<long[]> readWritableRanges(int pid, boolean strictHeapOnly) throws Exception {
        List<long[]> out = new ArrayList<>();
        List<long[]> anonFallback = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-101,-93,-128,126,83,96}, 180) + pid + com.pp.gossiphub.Guard.d(new byte[]{-96,-61,-84,-100,120}, 143)));
        String line;
        while ((line = br.readLine()) != null) {
            if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{67,-16,-42,-19,-81,-34}, 99))) continue;
            if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{-90,-52,-94,-112,42}, 137)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{76,-15,-40,-77,-85,-101,112,19}, 99)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{108,20,-28,-50,-37,-79,-113,51}, 67))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-63,-45,-88,-108,119,22}, 129)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{60,80,32,4}, 18)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-94,-60,-82,-116,112}, 140))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{74,-30,-48,-75}, 100)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{106,23,-10,-57}, 68)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{11,-6,-64,-86,-125,104}, 106))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{0,-19,-38,-92}, 107)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{126,88,50,2,-31,-61,-93,-120,98,91,39,10,-29}, 18)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-3,-74,-112,98,65,42}, 166))) {
                continue;
            }
            boolean isNamedLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{38,-3,-43,-75,-105,34,91,63,23,-9,-20,-65,-112,124,67,33,14,-47}, 125))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{113,40,6,-24,-56,-1,-87,102,79,30}, 42))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{56,-29,-49,-81,-79,-60,110,95,46,30,-10}, 99))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{71,90,52,22,-10,-115,-68,-112,121,82,62,29,-1,-52}, 28));
            if (!isNamedLuaHeap) {
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{106,38,95}, 54), 6);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{50,-22,-14,-69,-128,97,88,32,79,-58,-52,-66,-119,101,91,104,14,-11,-123,-86,-116,118,1,50,42,16,-13,-43,-75,-99}, 119));
            return;
        }
        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            RandomAccessFile memProbe = null;
            try {
                memProbe = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{7,55,20,-22,-57,-20}, 40) + pid + com.pp.gossiphub.Guard.d(new byte[]{-93,-58,-81,-124}, 140), com.pp.gossiphub.Guard.d(new byte[]{-69,-97}, 201));
            } catch (Throwable permEx) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-109,-119,70,92,61,5,-65,-7,-125,-51,94,68,37,29,-88,-43,-93,-108,113,74,48,4,-28,-65,-106,-87,-119,105,84,121,42,-8,-39,-95,-44,92,124,113,25,-31,-114,-101,-95,43,121,44,28,-13,-49,-85,-125,112,11}, 214));
                return;
            } finally {
                if (memProbe != null) try { memProbe.close(); } catch (Throwable ignored) {}
            }
            final List<long[]> ranges = readWritableRanges(pid, true);
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{50,-22,-5,-69,-45,96,84,49,11,-17,-49,-96,-114,42,68,45,10,-23,-41,-67,-61,123,68,52}, 119));
                return;
            }

            final byte[] bEnergy = com.pp.gossiphub.Guard.d(new byte[]{-63,-83,-121,115,71,70}, 164).getBytes(com.pp.gossiphub.Guard.d(new byte[]{27,42,-37,-2,-97}, 90));
            final byte[] bEnergyVal = com.pp.gossiphub.Guard.d(new byte[]{0,-22,-58,-80,-122,121,73,95,49,9,-2}, 101).getBytes(com.pp.gossiphub.Guard.d(new byte[]{7,54,-57,-22,-117}, 70));
            final byte[] bLastEnergy = com.pp.gossiphub.Guard.d(new byte[]{-17,-2,-84,-66,-115,105,121,53,31,-21,-33,-82}, 130).getBytes(com.pp.gossiphub.Guard.d(new byte[]{95,110,31,50,-45}, 30));
            final byte[] bMValue = com.pp.gossiphub.Guard.d(new byte[]{82,1,11,-3,-41,-81,-100}, 63).getBytes(com.pp.gossiphub.Guard.d(new byte[]{11,58,-53,-18,-113}, 74));
            final byte[] bAnimTo = com.pp.gossiphub.Guard.d(new byte[]{83,2,21,-49,-33,-95,-116,86,88,60,25,-14,-58,-72,-97,97,122,34}, 62).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-32,-109,-100,-73,84}, 161));
            final byte[] bPropType = com.pp.gossiphub.Guard.d(new byte[]{-54,-98,-97,99,91,47,27,-4,-34,-110,-100,116,70}, 175).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-42,-27,-106,-67,90}, 151));
            final byte[] bGold = com.pp.gossiphub.Guard.d(new byte[]{95,56,26,-15}, 56).getBytes(com.pp.gossiphub.Guard.d(new byte[]{0,51,60,-41,-12}, 65));
            final byte[] bGd = com.pp.gossiphub.Guard.d(new byte[]{60,30}, 91).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-58,-11,-122,-83,74}, 135));
            final byte[] bGem = com.pp.gossiphub.Guard.d(new byte[]{-41,-86,-125}, 176).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-120,-69,68,111,12}, 201));
            final byte[] bFgem = com.pp.gossiphub.Guard.d(new byte[]{18,-12,-41,-68}, 116).getBytes(com.pp.gossiphub.Guard.d(new byte[]{85,96,17,56,-39}, 20));
            final byte[] bGemGive = com.pp.gossiphub.Guard.d(new byte[]{87,42,3,-46,-21,-94,-100,108}, 48).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-110,-95,82,121,6}, 211));
            final byte[] bGemBuy = com.pp.gossiphub.Guard.d(new byte[]{55,10,-29,-14,-114,-98,115}, 80).getBytes(com.pp.gossiphub.Guard.d(new byte[]{111,30,47,-62,-29}, 46));
            final byte[] bGoldGive = com.pp.gossiphub.Guard.d(new byte[]{74,35,7,-18,-10,-113,-114,112,64}, 45).getBytes(com.pp.gossiphub.Guard.d(new byte[]{41,-44,-27,-116,-83}, 104));
            final byte[] bGoldBuy = com.pp.gossiphub.Guard.d(new byte[]{-37,-76,-106,125,103,21,3,-20}, 188).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-54,-7,-118,-95,78}, 139));
            final byte[] bValueKey = com.pp.gossiphub.Guard.d(new byte[]{97,87,57,1,-10}, 23).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-13,-126,-77,70,103}, 178));

            final byte[] bLevel = com.pp.gossiphub.Guard.d(new byte[]{36,2,-16,-64,-88}, 72).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-31,-20,-99,-76,85}, 160));
            final byte[] bUserLevel = com.pp.gossiphub.Guard.d(new byte[]{26,-3,-56,-66,-89,111,95,45,11}, 111).getBytes(com.pp.gossiphub.Guard.d(new byte[]{55,-58,-9,-102,-69}, 118));
            final byte[] bExp = com.pp.gossiphub.Guard.d(new byte[]{-5,-59,-84}, 158).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-54,-7,-118,-95,78}, 139));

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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-80,-50,-81,-109,120,21}, 159) + pid + com.pp.gossiphub.Guard.d(new byte[]{0,35,8,-31}, 47), "r");
                        FileChannel ch = raf.getChannel();
                        byte[] buf = new byte[1048576];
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-95,-35,-66,-124,105,6}, 142) + pid + com.pp.gossiphub.Guard.d(new byte[]{-69,-34,-73,-100}, 148), "r");
                        FileChannel ch = raf.getChannel();
                        byte[] buf = new byte[1048576];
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{117,21,14,-95,-52}, 52) + ms + com.pp.gossiphub.Guard.d(new byte[]{95,114,29,-80,-29,-114,-95,-52,103,10,37,73,-21}, 35) + getGameMaxLevel());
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
            String coinsStr = (refGold >= 0) ? String.valueOf(refGold) : com.pp.gossiphub.Guard.d(new byte[]{-91,-118}, 136);
            String gemsStr = (refGem >= 0) ? String.valueOf(refGem) : com.pp.gossiphub.Guard.d(new byte[]{94,-65}, 115);
            emit(com.pp.gossiphub.Guard.d(new byte[]{108,10,23}, 45) + hitCount + "|" + ms + "|" + enStr + "|" + coinsStr + "|" + gemsStr + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-35,-53}, 152) + t.getMessage());
        }
    }

    private static File rocketHitPrefsFile() {
        File p1 = new File(com.pp.gossiphub.Guard.d(new byte[]{70,-20,-58,-78,-124,43,71,35,21,-31,-80,-35,-78,-111,53,72,54,27,-4,-45,-95,-38,123,91,37,95,-4,-58,-84,-98,110,78,22,24,-11,-61,-93,-105,44,65,46,13,81,-20,-46,-65,-112,127,77,118,31,-1,-63,-6,-123,32,31,32,3,-17,-44,-87,-103,122,91,45,1,-11,-117,-68,-114,110}, 105));
        if (p1.exists()) return p1;
        return new File(com.pp.gossiphub.Guard.d(new byte[]{-82,-60,-34,-86,-100,51,78,41,28,-22,-104,-26,-38,119,92,63,95,-30,-64,-83,-122,105,95,100,1,-31,-45,-23,-106,108,66,48,4,-28,-64,-50,-81,-103,125,73,118,27,-8,-37,-5,-122,124,81,58,21,-5,-128,-91,-123,127,4,63,90,-87,-42,-87,-123,122,71,51,16,13,-5,-37,-81,-43,98,84,52}, 129));
    }

    private static int readIntPrefFromXml(String xml, String key, int defVal) {
        if (xml == null || key == null) return defVal;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{64,-14,-44,-83,-92,100,29,59,21,-2,-41,-20,-46}, 124) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{-85,-12,-76,-51,115,69,47,23,-28,-99,-99,-10,-48,35,103,62,82,-79,-107,-118,-122,62,28,109,79}, 137))
                    .matcher(xml);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Throwable ignored) {}
        return defVal;
    }

    private static String upsertIntPrefXml(String xml, String key, int val) {
        if (xml == null || xml.trim().isEmpty()) {
            xml = com.pp.gossiphub.Guard.d(new byte[]{-17,-51,105,93,35,78,-5,-55,-71,-103,96,71,41,91,-94,-107,-19,-46,38,0,90,48,30,-13,-33,-77,-105,127,10,113,0,-32,-43,-1,-55,55,15,61,25,-19,-59,-82,-120,100,72,40,0,-71,-124,-69,-124,115,56,30,98,66,-111,-122,-76,-103,103,8,95,72,-68,-33,-80,-128,49,36}, 211);
        }
        String entry = com.pp.gossiphub.Guard.d(new byte[]{-8,-41,54,21,104,26,-4,-59,-16,-127,111,64,41,86,-88}, 216) + key + com.pp.gossiphub.Guard.d(new byte[]{-79,-110,-89,-111,99,91,40,81,-87}, 147) + val + com.pp.gossiphub.Guard.d(new byte[]{-97,-4,-44,36}, 189);
        String pat = com.pp.gossiphub.Guard.d(new byte[]{-114,-72,-98,123,114,62,71,-27,-53,-92,-115,58,4}, 178) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{23,8,0,-71,-57,-79,-125,123,72,113,73,-89,-106,-108,-125,45,7,24,16,-88,-114,-1,-31}, 53);
        if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
            return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
        }
        int idx = xml.lastIndexOf(com.pp.gossiphub.Guard.d(new byte[]{3,113,16,-3,-53,-28}, 63));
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
            return new String(buf, 0, n, com.pp.gossiphub.Guard.d(new byte[]{126,30,47,-91,-97}, 43));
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
                File dataDir = new File(com.pp.gossiphub.Guard.d(new byte[]{14,36,62,10,-4,-109,-65,-101,109,89,120,21,-6,-39,-3,-128,126,83,36,11,-7,-126,-93,-125,125}, 33));
                if (!dataDir.exists()) return false;
                dir.mkdirs();
            }
            String xml = readFileUtf8(f);
            if (setCoins >= 0) {
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-41,-15,-111,-76,89,118,1,46,-60,-32,-102,-84,64,116,9,38,-63,-23,-107}, 152), setCoins);
            }
            if (setStage >= 1) {
                int bossNext = ((setStage + 4) / 5) * 5;
                if (bossNext < setStage) bossNext = setStage + 5;
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-116,-92,70,97,114,27,46,-61,-24,-101,-81,93,115,9,59,-37,-31,-97,-80,92,112,2,40,-38,-18,-122}, 195), setStage);
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-19,-121,-89,-66,83,120,15,36,-55,-8,-114,-78,82,106,22,60,-63,-30,-113,-69,79,127,11,46,-34,-10,-122,-88,84,104,5,47,-35,-19,-123,-119,-69,81}, 162), bossNext);
                int curWins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-13,-82,-128,121,122,76,10,21,-11,-55}, 163), 0);
                if (curWins < setStage - 1) {
                    xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{50,-19,-63,-58,-69,-113,75,82,52,10}, 98), setStage - 1);
                }
            }
            String path = f.getAbsolutePath();
            String pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-80,-38,-68,-120,122,21,61,25,-29,-41,-6,-105,124,95,127,2,-32,-51,-90,-119,127,4,33,1,-13}, 159);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                fos.write(xml.getBytes(com.pp.gossiphub.Guard.d(new byte[]{66,98,19,89,-85}, 23)));
            }
            String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{44,-47,-13,-21,-47,60,64,38,16,-28,-113,-29,-114,44,14,63,83,-83,-64,-26}, 121) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{-12,-63,44,30,52,10,-8,-126,-94,-98,102,69,97,92,-90}, 212)
                    + com.pp.gossiphub.Guard.d(new byte[]{-97,-61,47,79,96,125,90,-56,-11,-97,-40,57,101,119,80,-77,-108,-80,-102,126,71,33,78,-87,-7,-126,-82,41}, 196) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{113,14,-12,-38,-88,-100,124,104,38,7,-15,-43,-95,-47}, 94) + path + com.pp.gossiphub.Guard.d(new byte[]{-111,-23}, 170)
                    + com.pp.gossiphub.Guard.d(new byte[]{52,30,-8,-37,-73,-46,38,7,126,78}, 87) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{89,-26,-36,-78,-128,116,84,16,30,-1,-55,-83,-103,50,8,36,14,-24,-53,-89,-62,55,22,15,126}, 118) + path;
            Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-73,-117}, 196), com.pp.gossiphub.Guard.d(new byte[]{23,58}, 58), fixCmd });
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
        if (com.pp.gossiphub.Guard.d(new byte[]{80,57,27,-14,-58}, 54).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{52,19,114,81,-84,-55,-94,-126,109,95,106,7,-23,-54,-93,-40,38}, 20) + key + com.pp.gossiphub.Guard.d(new byte[]{48,17,38,14,-30,-40,-87,-42,40}, 18) + formatNum(dVal) + com.pp.gossiphub.Guard.d(new byte[]{82,-81,-127,-13}, 112);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{-9,-116,101,71,38,18,-39,-41,-24,-116,96,77,90,99,95}, 203) + qKey + com.pp.gossiphub.Guard.d(new byte[]{91,-60,-60,-3,-125,117,95,39,20,-83,-115,-107,-77,46,118,96,75,-44,-44,-20,-54,59,29}, 121);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-3,-33,-95,-119}, 145).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{-71,-104,-9,-42,41,88,60,28,-10,-112,-95,-113,96,73,118,72}, 153) + key + com.pp.gossiphub.Guard.d(new byte[]{92,-67,-54,-70,-106,108,93,106,84}, 126) + iv + com.pp.gossiphub.Guard.d(new byte[]{-83,-114,-30,-46}, 143);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{120,15,-19,-49,-89,-125,-115,54,82,58,23,-4,-123,-11}, 68) + qKey + com.pp.gossiphub.Guard.d(new byte[]{-105,-120,-128,57,71,49,3,-5,-56,-15,-55,81,119,106,58,-84,-121,-104,-112,40,14,127,97}, 181);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-9,-41,-80}, 132).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{77,-29,-37,-68,-124,98,76,106,7,-23,-54,-93,-40,38}, 113) + key + com.pp.gossiphub.Guard.d(new byte[]{-69,-122}, 153) + iv + com.pp.gossiphub.Guard.d(new byte[]{-113,-3,-126,100,93,39,3,-21,-107}, 179);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{18,62,24,-7,-61,-89,-113,91,85,110,10,-30,-49,-92,-35,-35}, 46) + qKey + com.pp.gossiphub.Guard.d(new byte[]{77,-43,-13,-14,-74,32,23,19,57,-70,-8,-18,-33,45,82,52,45,23,-13,-37,-27}, 111);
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
                    if (com.pp.gossiphub.Guard.d(new byte[]{8,-14,-49,-47}, 98).equals(pt.valType)) {
                        String pat = com.pp.gossiphub.Guard.d(new byte[]{-6,-45}, 210) + java.util.regex.Pattern.quote(pt.keyName) + com.pp.gossiphub.Guard.d(new byte[]{-6,-85,101,31,110,47,-31,-101,-7,-57,35,18,23,91,-89,-112,-107,-52,46,26,126,63,-84,-6,-16,-14,-57,64,23,114,69,-80}, 216);
                        String numTxt = (Math.abs(dVal - Math.round(dVal)) < 0.0001 ? String.valueOf(Math.round(dVal)) : String.valueOf(dVal));
                        String next = updated.replaceAll(pat, com.pp.gossiphub.Guard.d(new byte[]{-74,-128}, 146) + numTxt);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    } else {
                        String next = upsertPrefXmlAuto(updated, pt.keyName, pt.valType, dVal);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    }
                }
                if (hitsInFile > 0) {
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                        fos.write(updated.getBytes(com.pp.gossiphub.Guard.d(new byte[]{38,-58,-9,-3,-41}, 115)));
                    }
                    String baseDir = com.pp.gossiphub.Guard.d(new byte[]{116,30,-8,-52,-74,-39,113,85,39,19,-66}, 91) + pkgDir;
                    if (!new File(baseDir).exists()) baseDir = com.pp.gossiphub.Guard.d(new byte[]{79,27,-1,-55,-67,-44,111,74,61,5,-71,-123,-5}, 96) + pkgDir;
                    String parentDir = f.getParent();
                    String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{-50,-13,-99,-59,51,30,38,0,-14,-58,-15,-35,108,14,104,25,-79,-113,-82,-56}, 155) + baseDir + com.pp.gossiphub.Guard.d(new byte[]{53,6,109,93,-11,-43,-71,-63,99,89,39,6,-96,-109,-25}, 21)
                            + com.pp.gossiphub.Guard.d(new byte[]{11,79,-93,-61,-20,-55,46,124,1,35,-92,-123,-103,-61,36,7,96,60,22,-14,-53,-75,-38,61,109,30,50,-75,-106}, 80) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{101,70,-89}, 71) + f.getAbsolutePath() + com.pp.gossiphub.Guard.d(new byte[]{-10,-56,50}, 212)
                            + com.pp.gossiphub.Guard.d(new byte[]{-91,-115,105,76,38,65,-73,-88,-113,-3,-34}, 198) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{74,-68,-122,-90,-116,110,77,37,64,73,-88,-115,-4,-39}, 104) + f.getAbsolutePath() + "\"";
                    Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{49,9}, 66), com.pp.gossiphub.Guard.d(new byte[]{106,5}, 71), fixCmd });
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
        int coins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-98,-74,72,111,0,41,-40,-11,-99,-89,83,103,9,59,-64,-19,-120,-82,-84}, 209), 0);
        int stage = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{10,34,-60,-29,-116,-91,-84,65,110,29,45,-33,-3,-121,-71,89,103,25,50,-34,-18,-100,-86,88,104,0}, 69), 1);
        int wins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{18,13,-31,-26,-37,-81,-85,114,84,42}, 66), 0);
        int rockets = 0;

        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
        File rf = rocketHitPrefsFile();
        if (rf.exists()) {
            prefGoldTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{100,12,46,-55,-22,-125,-74,91,119,13,53,-63,-45,-31,-98,-77,82,116,10}, 43), com.pp.gossiphub.Guard.d(new byte[]{22,-16,-55}, 127), coins));
            prefLevelTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{116,28,62,-39,-6,-109,-90,75,96,19,39,-43,-21,-111,-93,67,121,7,40,-60,-8,-118,-96,82,102,14}, 59), com.pp.gossiphub.Guard.d(new byte[]{7,-29,-40}, 110), stage));
            java.util.regex.Matcher rm = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{-8,-118,108,85,28,44,85,-13,-35,-74,-97,36,26,127,45,-53,-106,-114,-39,56,18,19,29,-90,-38,-86,-122,124,77,122,68,-83,-119,-4,-66,101,11,22,124}, 196))
                    .matcher(xml);
            while (rm.find()) {
                String kn = rm.group(1);
                String low = kn.toLowerCase(java.util.Locale.US);
                int kv = 0;
                try { kv = Integer.parseInt(rm.group(2)); } catch (Throwable ignored) {}
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-71,-123,106,67,34,18}, 203)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-79,-126,99,66}, 208)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-100,103,64,59,29,-11}, 214)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-59,-77,-119,104,70,54}, 167)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-64,-88,-110}, 137))) {
                    if (kv > rockets) rockets = kv;
                    prefGemTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{-58,-96,-103}, 175), kv));
                } else if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{92,49,23}, 49)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-65,-105,103,85,35}, 211)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{93,57,13,-20,-49}, 46))) && kv >= 10 && kv <= 1000) {
                    dynamicMaxLevelHint = kv;
                } else if ((low.contains(com.pp.gossiphub.Guard.d(new byte[]{4,-2,-61,-95,-114,103,78,46}, 113)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{62,20,-26,-54,-94}, 82)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-18,-56,-70,-99,124}, 157))))) {
                    prefLevelTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{63,27,-32}, 86), kv));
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-3,-127,98,64,45,66}, 210) + pid + com.pp.gossiphub.Guard.d(new byte[]{-113,-46,-69,-112}, 160), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{102,0,25}, 39) + Math.max(hitCount, levelCount) + "|" + ms + "|" + stage + "|" + coins + "|" + rockets + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void classifyPrefKey(File f, String keyName, String valType, double dv,
            double[] bestVals /* [coins, fuel, gem, lv] */) {
        if (Double.isNaN(dv) || Double.isInfinite(dv) || dv < 0 || dv > 1e12) return;
        String kn = keyName.toLowerCase(java.util.Locale.US);
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{53,9,18,-5,-50,-88,-102,119,73}, 65)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-45,-76,-99}, 155)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{35,17,-31,-63,-72,-97,97}, 85)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-68,-127,99}, 170))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{73,52,24,-17,-46}, 62)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-16,-46,-65,-110,124,71}, 152)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{2,-5,-39,-87}, 111)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-31,-34,-91,-127,106}, 146))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-53,-82,-107,120}, 159)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-46,-86,-128,115,65}, 164)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-35,-78,-110,104,95,55,12}, 190)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-85,-113,122,91}, 204))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-79,-97,103,71,39,30,-16,-59,-95,-115,101}, 215)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-41,-94,-125,102,65,35}, 147)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{43,13,-21,-56,-77,-117,112}, 74))) {
            return;
        }
        if ((kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-64,-83,-109,102,76,62,2,-22}, 173)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{85,54,14,-54,-40,-74,-124,116,92}, 56)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{104,84,46,24,-12,-37,-77,-125,113,95}, 28))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-41,-93,-105,121,107,63,23,-25,-43,-93}, 153)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{92,49,23,-3,-39,-83,-116,111}, 49)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-3,-57,-77,-121,105,87,55,3,-26,-59}, 137)))
                && dv >= 5 && dv <= 1000) {
            dynamicMaxLevelHint = (int) Math.round(dv);
            return;
        }
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-53,-88,-113,107}, 168)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{9,-24,-37,-81}, 106)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-28,-57,-87,-125,124}, 137)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-73,-128,98,73}, 208))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{10,-26,-54,-92,-118,96,71}, 104)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{80,60,30,-3,-47,-67}, 52)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-48,-92,-124,-106,106}, 131)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-91,-112,118,81,39,15,-29,-26}, 198))) {
            prefGoldTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[0]) bestVals[0] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{28,-20,-35,-69}, 122)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{113,84,39}, 22)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-82,-70,-116,122,69}, 161)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-57,-93,-105,106}, 147))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{2,-2,-57,-86,-100}, 114)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{69,33,21,-2,-37,-65,-111}, 54)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-84,-127,102,69}, 205))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-80,-112}, 152)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-23,-51,-75,-121,114}, 133)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-67,-111,114,64,37}, 213)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{2,-8,-34,-68}, 114))) {
            prefEnTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[1]) bestVals[1] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{15,-29,-60,-71,-99}, 109)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{125,91,37,2,-32}, 19)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-93,-122,111}, 196)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-10,-40,-79,-126,97,67,40}, 146))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-26,-42,-70,-111,117,65,83}, 133)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-57,-67,-102,117,65}, 179)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{52,54,29,-10,-39,-81}, 64)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{6,-4,-47,-70,-107,123}, 116))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-44,-70,-101,96,70,52,2}, 182)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{0,-19,-52,-92,-116,124}, 109)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{30,-28,-34,-84,-113,100,66}, 109)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{46,20,-3,-41}, 91)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{77,43,15,-25}, 37))) {
            prefGemTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[2]) bestVals[2] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{29,-11,-39,-85,-127}, 113)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-63,-91,-111,104,75}, 178)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{95,38,16,-32}, 40)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-57,-87,-125}, 137))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-58,-90,-121,117}, 139)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-56,-72,-106,124}, 186)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-1,-40,-88,-117,108}, 139)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-40,-67,-99,119}, 181))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{5,-31,-62,-94,-113,96,79,45,4,-30,-48,-96,-120}, 112)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-102,124,95,41,5,-2,-59,-83,-111,99,73}, 208))) {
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
        if (isCmtMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{28,-15,-48,-14,-106,99,74,44,18,-28,-52,-96,-110,117,31,51,29,-9,-35,-72,-124,103,64,38,2,-12}, 127);
        else if (isCcMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-45,-96,-125,35,126,42,19,-50,-55,-86,-113,107,67,109,33,-23,-63,-48,-83,-66,110,78,51,10,-3,-59}, 176);
        else if (isPinJamMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-91,-118,105,13,50,8,-18,-79,-44,-68,-111}, 198);

        File baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{102,12,-26,-46,-92,-53,103,67,53,1,80}, 73) + pkgDir);
        if (!baseData.exists()) baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{56,82,52,0,-14,-99,-92,-125,106,92,98,92,-92}, 23) + pkgDir);

        File prefsDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{21,-19,-59,-79,-121,101,127,79,44,24,-6,-56}, 102));
        File[] pFiles = prefsDir.listFiles();
        if (pFiles != null) {
            for (File f : pFiles) {
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (!fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-100,-87,-99,99}, 178)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{92,55,10}, 59)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-82,-114,116,64,38,2,-15,-60}, 200))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{46,30,-3,-64,-92,-100,96,70}, 79)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-29,-59,-96,-121,99,79,80,53}, 133)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{48,20,-30,-63,-81}, 81))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-46,-94,-127,99,73,34,20,-23,-39}, 179)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-49,-73,-111,99,79,10,26,-4,-58,-72,-106,102,77,44,24,-30,-59,-89,-101}, 186))) continue;
                String xml = readFileUtf8(f);
                java.util.regex.Matcher mi = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-22,-35,125,93,38,13,-4,-64,-96,-118,112,77,38,6,-23,-45,-17,-71,119,8,44,0,-19,-6,-125,-1,-44,64,100,123,37,-68,-97,-9,-88,96,25,39,17,-29,-37,-88,-47,41,2,100,87,-36,-106,-24,-35,94,9,105,95,69,-62,-109,-121,-53,55,0,5,92,-65,-118,-3,-47}, 214))
                        .matcher(xml);
                while (mi.find()) {
                    try {
                        classifyPrefKey(f, mi.group(2), mi.group(1), Double.parseDouble(mi.group(3)), bestVals);
                    } catch (Throwable ignored) {}
                }
                java.util.regex.Matcher ms = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-70,-42,-80,-111,107,79,39,3,13,-74,-46,-70,-105,124,5,117,94,-50,-22,-15,-81,58,25,109,53,-45,-110,-106,-64,55,0,106,89,-34,-108,-18,-37,92,11,23,97,71,-64,-107,-127,-55,53,14,11,94,-67,-116,-5,-51,63,92,58,31,-27,-59,-83,-41}, 134))
                        .matcher(xml);
                while (ms.find()) {
                    try {
                        classifyPrefKey(f, ms.group(1), com.pp.gossiphub.Guard.d(new byte[]{84,50,23}, 39), Double.parseDouble(ms.group(2)), bestVals);
                    } catch (Throwable ignored) {}
                }
            }
        }

        // Also scan JSON/XML/ES3/text save files inside /files/
        File filesDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{-20,-64,-92,-126,117}, 138));
        File[] fList = filesDir.listFiles();
        if (fList != null) {
            for (File f : fList) {
                if (!f.isFile() || f.length() <= 2 || f.length() > 512L * 1024L) continue;
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-60,-11,-123,117,84}, 137)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{95,41,27,-22,-48}, 60)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{84,50,8,-18,-40,-76,-101,119,65,61,28,-4}, 61))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{126,78,45,16,-12,-52,-80,-106}, 31)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-2,-34,-92,-112,118,82,33,20}, 152))) continue;
                if (!(fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{98,1,-7,-58,-90}, 76)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-125,-65,-118,124}, 173)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{102,3,-25,-47}, 72)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{118,18,-27,-122}, 88)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{125,6,-23,-60}, 83)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{121,14,-8,-40}, 87)))) {
                    continue;
                }
                String raw = readFileUtf8(f);
                java.util.regex.Matcher mj = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{87,-68,-24,-109,-36,74,78,99,23,-68,-122,-13,-74,38,10,27,30,-74,-113,-10,-39,125,54,28,1,15,-79,-128,-123,-117,61,30,120,75,-56,-126,-4,-55,82,5,101,83,-79,-10,-25,-77,55,11,124,57,-88,-117,-2,-55}, 117))
                        .matcher(raw);
                while (mj.find()) {
                    try {
                        classifyPrefKey(f, mj.group(1), com.pp.gossiphub.Guard.d(new byte[]{80,42,23,-7}, 58), Double.parseDouble(mj.group(2)), bestVals);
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-121,-73,-108,106,71,108}, 168) + pid + com.pp.gossiphub.Guard.d(new byte[]{-82,-51,-38,-77}, 129), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{-35,-3,-90}, 156) + hitCount + "|" + ms + "|" + fuel + "|" + coins + "|" + boost + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void handleScan(String valStr, String mode, String kind) {
        stopFreeze();
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-54,-46}, 143) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{27,51,10,-72,-39,-71,-127,52,65,39,31,-2,-58,-96,-118}, 59));
            return;
        }
        final String sk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{58,-48,-8,-114,-68,67}, 127) : kind.trim().toUpperCase();
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-58,-34,-120,-114,-119,127,81,53,31,-70,-41,-83,-102,116,80,38}, 131));
            return;
        }
        if (Math.abs(dTarget) < 0.0001) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{39,-3,-27,-47,-86,-104,110,27,52,22,-10,-102,-84,-112,102,92,114,7,-15,-61,-69,-120,44,3,116,84,-88,-106,-17,-59,98,76,48,65,-45,-4,-33,-77}, 98));
            return;
        }

        final boolean isXlua = com.pp.gossiphub.Guard.d(new byte[]{-32,-101,-93,84}, 184).equals(mode);
        final boolean scanInt = com.pp.gossiphub.Guard.d(new byte[]{60,-55,-17,-107}, 125).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{63,-37,-32}, 118).equals(mode);
        final boolean scanDbl = isXlua || com.pp.gossiphub.Guard.d(new byte[]{-5,-116,-84,88}, 186).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{24,57,-42}, 92).equals(mode);
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;
        final long dTargetBits = Double.doubleToRawLongBits(dTarget);

        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            final List<long[]> ranges = readWritableRanges(pid, isXlua || com.pp.gossiphub.Guard.d(new byte[]{89,126,23}, 29).equals(mode));
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{115,41,58,-4,-110,-93,-107,110,74,44,14,-25,-49,-23,-113,102,75,32,68,-18,-57,-84,-113,-115,103,29,116,12,-5,-48,-84,-41,35,70,116,26,-4,-111,-73,-114,99,72,101}, 54));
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-124,-70,-101,103,68,105}, 171) + pid + com.pp.gossiphub.Guard.d(new byte[]{-3,-100,117,66}, 210), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-17,-120,-86,65}, 168).equals(sk)) {
                goldAddrs = outAddrs; goldTypes = outTypes; goldCount = total;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-109,-74,95}, 212).equals(sk)) {
                gemAddrs = outAddrs; gemTypes = outTypes; gemCount = total;
            } else {
                hitAddrs = outAddrs; hitTypes = outTypes; hitCount = total;
            }

            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-60,-55}, 150) + total + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-16,-88}, 181) + t.getMessage());
        }
    }

    private static void handleRefine(String valStr, String kind) {
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-42,-50}, 147) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-22,-128,123,7,40,10,-16,-125,-80,-108,110,113,87,51,27}, 202));
            return;
        }
        String rk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{41,-59,-17,-101,-81,94}, 108) : kind.trim().toUpperCase();
        long[] rAddrs = com.pp.gossiphub.Guard.d(new byte[]{-14,-101,-65,86}, 181).equals(rk) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{127,18,59}, 56).equals(rk) ? gemAddrs : hitAddrs);
        byte[] rTypes = com.pp.gossiphub.Guard.d(new byte[]{98,11,47,-58}, 37).equals(rk) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{-20,-113,-92}, 171).equals(rk) ? gemTypes : hitTypes);
        int rCnt = com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72).equals(rk) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{115,22,63}, 52).equals(rk) ? gemCount : hitCount);
        if (rCnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{121,39,46,-8,-56,-9,6,-118,-96,-34,82,-62,-45,-82,-128,45,74,34,24,-6,-36}, 60));
            return;
        }
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{55,-19,-7,-95,-104,108,64,34,14,-87,-58,-78,-117,103,65,49}, 114));
            return;
        }
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;

        long t0 = System.currentTimeMillis();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{64,-2,-33,-93,-120,37}, 111) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{81,-16,-39,-74}, 126), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-120,-95,65,104}, 207).equals(rk)) goldCount = keep;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-105,-86,67}, 208).equals(rk)) gemCount = keep;
            else hitCount = keep;
            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{46,-25}, 124) + keep + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{110,54}, 43) + t.getMessage());
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
    }

    private static void handleSetLevel(String valStr) {
        long lvTarget;
        try {
            lvTarget = Math.round(Double.parseDouble(valStr.trim()));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-125,-103,77,77,52,0,-20,-10,-38,-3,-112,126,76,60,20,-73,-40,-96,-103,113,87,35}, 198));
            return;
        }
        int maxCap = getGameMaxLevel();
        if (lvTarget < 1L) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{103,61,44,26,-24,-40,-80,-37,119,76,43,3,-74,-41,-79,-45,115,69,112,3,-21,-52,-65,-97,42,24}, 34));
            return;
        }
        if (lvTarget > (long) maxCap) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-59,-19,-111,-93,73,123,0,35,-47,-36}, 137) + lvTarget + "|" + maxCap + "|" + cachedCurLevel);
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-78,108,94,52,89,-1,-42,-69,-112,52,64,38,16,-9,-54,-18,-98,111,89,47,12,-26,-121,-32,-59,112,66,50,65,98,5,31,-3,-67,110,78,54,88,-60,-49,-69,-105,51,115,61,28}, 191));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-100,-71,114}, 208) + Math.max(wrote, (prefOk || prefExtra > 0) ? 1 : 0) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!isGossipMode()) {
            int prefWrote = writePrefTargetsSafe(prefLevelTargets, (double) lvTarget);
            int memWrote = 0;
            if (ensureAttached() && levelCount > 0) {
                memWrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{123,33,63,-12,-41,-87,-108,114,66,48,84,-94,-110,-67,-107,121,75,33,76,-22,-55,-67,-127,104,72,101,13,-19,-126,-90,-127,-110,123,29,122,91,-18,-40,-88,-41,-12,-81,-11,83,-45,-60,-92,-128,46,126,53,5,-23,-119,-119,-117,106}, 62));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{17,42,-25}, 93) + Math.max(memWrote, prefWrote) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{36,-4,-40,-47,-82,-113,114,74,121,48,-10,-60,-73,-101,97,18,56,3,-81,-64,-94,-104,43,88,60,6,-23,-49,-85,-125}, 97));
            return;
        }
        if (levelCount <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{26,2,-40,-46,-81,-97,107,24,16,25,-26,-57,-70,-126,49,120,46,28,-17,-61,-71,-54,107,71,38,20,-31,-124,-91,-117,115,83,75,126,91,-68,-49,-69,-119,56,-43,-52,-44,-76,-14,-89,-123,127,15,29,20,-30,-56,-22,-88,100,75}, 95));
            return;
        }
        int wrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
        if (expCount > 0) {
            writeAddrArray(0.0, expAddrs, expTypes, expCount);
        }
        cachedCurLevel = (int) lvTarget;
        emit(com.pp.gossiphub.Guard.d(new byte[]{19,40,-31}, 95) + wrote + "|" + lvTarget + "|" + maxCap);
    }

    private static void handleBoostAll(String enStr, String goldStr, String gemStr) {
        if (!ensureAttached() && prefGoldTargets.isEmpty() && prefEnTargets.isEmpty() && prefGemTargets.isEmpty()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{37,3}, 96) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{71,-17,-42,-28,-115,109,85,96,45,11,-13,-46,-78,-108,126}, 103));
            return;
        }
        int okParts = 0;
        if (!isRocketHit()) {
            okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-108,-66,74,124,10,53}, 209), enStr);
        }
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-123,-82,76,91}, 194), goldStr);
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{2,33,-50}, 69), gemStr);
        if (okParts <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{93,75,6,25,-11,-54,-14,-64,48,78,45,25,-27,-60,-92,-55,97,73,102,2,-27,-50,-89,-63,38,63,74,60,12,-69,88,67,89,55,119,32,0,-4,-110,-126,-119,97,77,109,45,-25,-58}, 24));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{-21,-119,-101}, 169) + okParts + "|" + enStr + "|" + goldStr + "|" + gemStr);
    }

    private static int tryQuickApply(String kind, String valStr) {
        try {
            double dVal = Double.parseDouble(valStr.trim());
            if (isRocketHit()) {
                long iv = Math.max(0L, Math.min(com.pp.gossiphub.Guard.d(new byte[]{96,9,41,-64}, 39).equals(kind) ? 99999999L : 9999L, Math.round(dVal)));
                dVal = iv;
                int wrote = 0;
                int cnt = com.pp.gossiphub.Guard.d(new byte[]{-24,-127,-95,72}, 175).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66).equals(kind) ? gemCount : levelCount);
                if (targetPid > 0 && cnt > 0) wrote = writeHitsForKind(dVal, kind);
                boolean pOk = com.pp.gossiphub.Guard.d(new byte[]{-108,-67,93,116}, 211).equals(kind) && writeRocketHitPrefsSafe((int) iv, -1);
                int xOk = writePrefTargetsSafe(com.pp.gossiphub.Guard.d(new byte[]{-124,-83,77,100}, 195).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-31,-128,-87}, 166).equals(kind) ? prefGemTargets : prefLevelTargets), dVal);
                return (wrote > 0 || pOk || xOk > 0) ? 1 : 0;
            }
            if (!isGossipMode()) {
                List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{2,43,-49,-26}, 69).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-26,-123,-110}, 161).equals(kind) ? prefGemTargets : prefEnTargets);
                int pw = writePrefTargetsSafe(pts, dVal);
                int mw = (targetPid > 0) ? writeHitsForKind(dVal, kind) : 0;
                return (pw > 0 || mw > 0) ? 1 : 0;
            }
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{106,3,39,-50}, 45).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{52,-41,-4}, 115).equals(kind) ? gemCount : hitCount);
            if (cnt <= 0) return 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(kind) || com.pp.gossiphub.Guard.d(new byte[]{82,113,30}, 21).equals(kind)) refreshCachedNumTStr(Math.round(dVal));
            return writeHitsForKind(dVal, kind) > 0 ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void handleSet(String valStr, boolean force, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{54,-36,-12,-126,-88,87}, 115) : kind.trim().toUpperCase();
        if (com.pp.gossiphub.Guard.d(new byte[]{119,31,47,-35,-5}, 59).equals(k)) {
            handleSetLevel(valStr);
            return;
        }
        double dVal;
        try {
            dVal = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{7,29,-55,-15,-56,-68,-112,114,94,121,22,-30,-37,-73,-111,97}, 66));
            return;
        }

        if (isRocketHit()) {
            long iv = Math.round(dVal);
            if (com.pp.gossiphub.Guard.d(new byte[]{15,40,-54,-31}, 72).equals(k)) {
                iv = Math.max(0L, Math.min(99999999L, iv));
                dVal = iv;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{41,-56,-31}, 110).equals(k)) {
                iv = Math.max(1L, Math.min(9999L, iv));
                dVal = iv;
            } else {
                handleSetLevel(valStr);
                return;
            }
            boolean hasProc = ensureAttached();
            int wrote = 0;
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{21,62,-36,-21}, 82).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{63,-46,-5}, 120).equals(k) ? gemCount : hitCount);
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{7,45,-62,-30,-102,-73,90,108,2,28}, 73) + cnt);
                    return;
                }
                wrote = writeHitsForKind(dVal, k);
            }
            boolean prefOk = false;
            int extraPrefOk = 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213).equals(k)) {
                prefOk = writeRocketHitPrefsSafe((int) iv, -1);
                if (freezeGoldOn) freezeGoldVal = dVal;
            } else {
                extraPrefOk = writePrefTargetsSafe(prefGemTargets, dVal);
                if (freezeGemOn) freezeGemVal = dVal;
            }
            if (wrote == 0 && !prefOk && extraPrefOk == 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-46,-54,-102,-124,118,92,113,34,-32,-51,-90,-119,127,10,1,1,-13,-122,-29,-60,119,67,49,64,-99,4,28,-4,-70,111,77,55,87,-59,-52,-70,-112,50,112,60,3}, 151));
                return;
            }
            emit(com.pp.gossiphub.Guard.d(new byte[]{15,11}, 88) + Math.max(wrote, (prefOk || extraPrefOk > 0) ? 1 : 0) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!isGossipMode()) {
            List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{97,10,40,-57}, 38).equals(k) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-118,-87,70}, 205).equals(k) ? prefGemTargets : prefEnTargets);
            int prefWrote = writePrefTargetsSafe(pts, dVal);
            boolean hasProc = ensureAttached();
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{104,1,33,-56}, 47).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{28,63,-44}, 91).equals(k) ? gemCount : hitCount);
            int memWrote = 0;
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-100,-76,85,107,17,62,-43,-27,-119,-107}, 210) + cnt);
                    return;
                }
                memWrote = writeHitsForKind(dVal, k);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{110,54,57,-28,-58,-65,-59,53,3,47,14,-10,-6,-98,-76,-110,59}, 43) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-66,-101,-4,-113,123,73,120,-107,12,20,-12,-78,103,69,63,79,-35,-44,-94,-120,42,104,36,11}, 158));
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{7,16,50,-39}, 64).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-128,-93,72}, 199).equals(k) && freezeGemOn) freezeGemVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{120,18,62,-56,-2,-127}, 61).equals(k) && freezeEnOn) freezeEnVal = dVal;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-111,-103}, 198) + Math.max(memWrote, prefWrote) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{36,-4,-40,-47,-82,-113,114,74,121,48,-10,-60,-73,-101,97,18,56,3,-81,-64,-94,-104,43,88,60,6,-23,-49,-85,-125}, 97));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{109,6,36,-61}, 42).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{84,119,28}, 19).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{30,6,-51,-39,-89,-42,84,65,39,29,-79,-29,-74,-128,110,12,10,6,-27,-120,-95,-113,119,87,55}, 91));
            return;
        }
        if (cnt > 150 && !force) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{99,9,46,-50,-10,-101,-66,72,102,56}, 45) + cnt);
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{-105,-96,66,105}, 208).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175).equals(k)) {
            refreshCachedNumTStr(Math.round(dVal));
        }
        int wrote = writeHitsForKind(dVal, k);
        if (com.pp.gossiphub.Guard.d(new byte[]{63,-40,-6,-111}, 120).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-42,-11,-126}, 145).equals(k) && freezeGemOn) freezeGemVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-51,-23,-125,-73,67,122}, 136).equals(k) && freezeEnOn) freezeEnVal = dVal;
        emit(com.pp.gossiphub.Guard.d(new byte[]{54,-4}, 97) + wrote + "|" + formatNum(dVal) + "|" + k);
    }

    private static void handleFreeze(String valStr, boolean on, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{-11,-127,-85,95,107,18}, 176) : kind.trim().toUpperCase();
        if (!on) {
            if (com.pp.gossiphub.Guard.d(new byte[]{111,8,42,-63}, 40).equals(k)) freezeGoldOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-1,-110,-69}, 184).equals(k)) freezeGemOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-110,-91,-83,72,120}, 193).equals(k)) serveLockOn = false;
            else freezeEnOn = false;
            if (!freezeEnOn && !freezeGoldOn && !freezeGemOn && !serveLockOn) stopFreeze();
            emit(com.pp.gossiphub.Guard.d(new byte[]{13,22,-71,-44,-9,-102}, 75) + k);
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{90,66}, 31) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-119,-95,-108,38,75,43,23,-94,-45,-75,-79,-112,116,82,60}, 169));
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{52,-61,-9,-110,-90}, 103).equals(k)) {
            if (!isGossipMode()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{39,-3,-13,-38,-84,-117,121,27,25,22,-15,-39,-10,-103,123,80,57,81,-7,-36,-18,-126,98,71,51,73,-18,-56,-76,-59,67,76,49,18,-23,-17,-98,-107,-99,105,88,54,10}, 98));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{24,1,-83,-57}, 94) + sv + com.pp.gossiphub.Guard.d(new byte[]{-15,-1,-114,-72,95,109,59}, 141) + (res != null ? res[0] : 0) + "|" + (res != null ? res[2] : 0));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-34,-9,-101,-78}, 153).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-11,-108,-67}, 178).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{101,67,10,28,-20,-101,56,99,-71,23,23,0,-32,-36,-14,-94,105,65,45,77,-51,-57,-90,-55,110,78,52,22,-16}, 32));
            return;
        }
        if (cnt > 250) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-27,-113,-84,76,120,21,60,-54,-32,-66}, 171) + cnt);
            return;
        }
        double fv;
        try { fv = Double.parseDouble(valStr.trim()); } catch (Throwable t) { fv = 999.0; }
        if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{89,114,16,63}, 30).equals(k)) fv = Math.max(0.0, Math.min(99999999.0, Math.round(fv)));
            else fv = Math.max(1.0, Math.min(9999.0, Math.round(fv)));
        }
        if (!isScannerGame() && (com.pp.gossiphub.Guard.d(new byte[]{-32,-119,-87,64}, 167).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{25,56,-47}, 94).equals(k))) {
            refreshCachedNumTStr(Math.round(fv));
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{114,27,63,-42}, 53).equals(k)) {
            freezeGoldVal = fv;
            freezeGoldOn = true;
        } else if (com.pp.gossiphub.Guard.d(new byte[]{97,0,41}, 38).equals(k)) {
            freezeGemVal = fv;
            freezeGemOn = true;
        } else {
            freezeEnVal = fv;
            freezeEnOn = true;
        }
        writeHitsForKind(fv, k);
        startFreezeThreadIfNeeded();
        emit(com.pp.gossiphub.Guard.d(new byte[]{116,45,65,-13}, 50) + formatNum(fv) + "|" + k);
    }

    private static void startFreezeThreadIfNeeded() {
        if (freezeThread == null || !freezeThread.isAlive()) {
            freezeThread = new Thread(() -> {
                Thread.currentThread().setPriority(Thread.MIN_PRIORITY);
                while (freezeEnOn || freezeGoldOn || freezeGemOn || serveLockOn) {
                    try {
                        if (targetPid <= 0 || !new File(com.pp.gossiphub.Guard.d(new byte[]{26,36,1,-3,-46,-1}, 53) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{2,33,14,-25}, 45)).exists()) {
                            freezeEnOn = false; freezeGoldOn = false; freezeGemOn = false; serveLockOn = false;
                            break;
                        }
                        if (freezeEnOn) writeHitsForKind(freezeEnVal, com.pp.gossiphub.Guard.d(new byte[]{-61,-21,-127,-79,69,120}, 134));
                        if (freezeGoldOn) writeHitsForKind(freezeGoldVal, com.pp.gossiphub.Guard.d(new byte[]{49,-38,-8,-105}, 118));
                        if (freezeGemOn) writeHitsForKind(freezeGemVal, com.pp.gossiphub.Guard.d(new byte[]{-120,-85,64}, 207));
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
                    shProc = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-85,-97}, 216) });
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{22,-16,-51,-87,-113,58,77,57,7,-74}, 127) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-127,-116,-67,84,117}, 192)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{51,23,-24,-62,-94,-43,96,82,34,81}, 90) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-5,-118,-69,94,127}, 186)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{-53,-81,-112,-118,106,29,47,12,-13,-55,-67,-41}, 162) + fx + " " + fy + " " + fx + " " + fy + com.pp.gossiphub.Guard.d(new byte[]{85,-94,-122,-30,-5}, 117);
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{35,-46,-29,-10,-105}, 98)));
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
                            String c = com.pp.gossiphub.Guard.d(new byte[]{40,14,15,-21,-55,-4,-113,123,73,120}, 65) + tapX + " " + tapY + "\n";
                            os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{16,35,-52,-25,-124}, 81)));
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{94,106,33,77,-25}, 31) + tapX + "|" + tapY);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{-43,-75,-118,108,76,119,2,-12,-60,-13}, 188) + sx + " " + sy + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-115,-72,73,96,1}, 204)));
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
                        if (b.code.equals(com.pp.gossiphub.Guard.d(new byte[]{-1,-104}, 156) + a.code)) {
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
                        String prevCode = pfx + String.format(java.util.Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-9,-63,34,75}, 210), lv - 1);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{-24,-50,-49,-85,-119,60,79,59,9,-72}, 129) + tx + " " + ty + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{88,107,20,63,-36}, 25)));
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
        String cmd = com.pp.gossiphub.Guard.d(new byte[]{0,-26,-41,-77,-111,36,80,53,8,-16,-6,-98}, 105) + x1 + " " + y1 + " " + x2 + " " + y2 + com.pp.gossiphub.Guard.d(new byte[]{28,106,67,-87,-78}, 60);
        os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{105,20,37,-52,-19}, 40)));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{93,-31,-62,-96,-115,34}, 114) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-78,-47,-66,-105}, 157), "r");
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{100,26,-5,-57,-92,-55}, 75) + pid + com.pp.gossiphub.Guard.d(new byte[]{-93,-58,-81,-124}, 140), "r");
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

        final byte[] bMapItems = com.pp.gossiphub.Guard.d(new byte[]{123,106,57,18,-30,-8,-92,-118,99,94}, 22).getBytes(com.pp.gossiphub.Guard.d(new byte[]{85,96,17,56,-39}, 20));
        final byte[] bItems = com.pp.gossiphub.Guard.d(new byte[]{-54,-103,-116,112,70,47,18}, 167).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-119,-76,69,108,13}, 200));
        final byte[] bEmpty = com.pp.gossiphub.Guard.d(new byte[]{-13,-30,-71,-106,106,77,33,52,-7,-64,-70,-121}, 158).getBytes(com.pp.gossiphub.Guard.d(new byte[]{88,107,20,63,-36}, 25));
        final byte[] bCode = com.pp.gossiphub.Guard.d(new byte[]{83,2,31,-12,-34,-68}, 62).getBytes(com.pp.gossiphub.Guard.d(new byte[]{23,38,-41,-6,-101}, 86));
        final byte[] bPos = com.pp.gossiphub.Guard.d(new byte[]{91,10,4,-4,-63,-72,-124,102,65,35}, 54).getBytes(com.pp.gossiphub.Guard.d(new byte[]{107,26,43,-50,-17}, 42));
        final byte[] bX = com.pp.gossiphub.Guard.d(new byte[]{119,102,32}, 26).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-123,-80,65,104,9}, 196));
        final byte[] bY = com.pp.gossiphub.Guard.d(new byte[]{-22,-7,-68}, 135).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-122,-75,70,109,10}, 199));
        final byte[] bComp = com.pp.gossiphub.Guard.d(new byte[]{57,44,-15,-34,-67,-97,97,67,41,5,-2,-38}, 84).getBytes(com.pp.gossiphub.Guard.d(new byte[]{13,56,-55,-32,-127}, 76));
        final byte[] bOrders = com.pp.gossiphub.Guard.d(new byte[]{-72,-85,124,64,53,21,-3,-35}, 213).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-61,-14,-125,-106,-73}, 130));
        final byte[] bSlotCount = com.pp.gossiphub.Guard.d(new byte[]{-94,-79,126,64,36,30,-54,-57,-78,-120,113}, 207).getBytes(com.pp.gossiphub.Guard.d(new byte[]{109,24,41,-64,-31}, 44));
        final byte[] bReqs = com.pp.gossiphub.Guard.d(new byte[]{-68,-81,125,75,60,25,-30,-40,-84,-123,98,72,49,23}, 209).getBytes(com.pp.gossiphub.Guard.d(new byte[]{118,5,54,-35,-6}, 55));
        final byte[] bState = com.pp.gossiphub.Guard.d(new byte[]{19,-62,-49,-81,-101,109,93}, 126).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-42,-27,-106,-67,90}, 151));
        final byte[] bWP = com.pp.gossiphub.Guard.d(new byte[]{-18,-3,-94,-113,-101,123,106,57,18,-3,-47,-84,-89,119,92,38,0}, 131).getBytes(com.pp.gossiphub.Guard.d(new byte[]{42,-39,-22,-127,-82}, 107));
        final byte[] bCodeKey = com.pp.gossiphub.Guard.d(new byte[]{61,-14,-40,-66}, 126).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-47,-4,-115,-92,69}, 144));
        final byte[] bRest = com.pp.gossiphub.Guard.d(new byte[]{-5,-22,-67,-121,119,92,2,10,-3,-39,-126,-98,103,75,45,21}, 150).getBytes(com.pp.gossiphub.Guard.d(new byte[]{116,7,48,-37,-8}, 53));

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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{96,30,-1,-61,-88,-59}, 79) + pid + com.pp.gossiphub.Guard.d(new byte[]{51,86,63,20}, 28), "r");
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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-3,-127,98,64,45,66}, 210) + pid + com.pp.gossiphub.Guard.d(new byte[]{20,55,28,-11}, 59), "r");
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
            byte[] pat = String.valueOf(val).getBytes(com.pp.gossiphub.Guard.d(new byte[]{4,55,-64,-21,-120}, 69));
            List<long[]> ranges = readWritableRanges(targetPid, true);
            RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-121,-73,-108,106,71,108}, 168) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-27,-124,109,74}, 202), "r");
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
        return writeHitsForKind(dVal, com.pp.gossiphub.Guard.d(new byte[]{34,-56,-32,-106,-92,91}, 103));
    }

    private static int writeHitsForKind(double dVal, String kind) {
        long[] addrs = com.pp.gossiphub.Guard.d(new byte[]{40,-63,-31,-120}, 111).equals(kind) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{121,24,49}, 62).equals(kind) ? gemAddrs : (com.pp.gossiphub.Guard.d(new byte[]{60,-54,-8,-120,-96}, 112).equals(kind) ? levelAddrs : hitAddrs));
        byte[] types = com.pp.gossiphub.Guard.d(new byte[]{61,-42,-12,-109}, 122).equals(kind) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{113,16,57}, 54).equals(kind) ? gemTypes : (com.pp.gossiphub.Guard.d(new byte[]{52,-46,-32,-112,-72}, 120).equals(kind) ? levelTypes : hitTypes));
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-124,-89,76}, 195).equals(kind) ? gemCount : (com.pp.gossiphub.Guard.d(new byte[]{38,-52,-2,-126,-86}, 106).equals(kind) ? levelCount : hitCount));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{114,12,-23,-43,-70,-41}, 93) + pid + com.pp.gossiphub.Guard.d(new byte[]{127,2,-21,-64}, 80), com.pp.gossiphub.Guard.d(new byte[]{90,48}, 40));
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
        return com.pp.gossiphub.Guard.d(new byte[]{39,12}, 72);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{46,-10,-6,-83,-107,112,64,100,32,-19,-56,-82,-1,-100,114,83,40,14,-71,-47,-92,-42,122,90,63,11,-79,-42,-96,-100,45,107,36,25,-6,-63,-73,-58,77,69,49,0,-18,-46}, 107));
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{53,-13}, 112) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-124,-86,-111,33,78,80,42,93,-18,-50,-76,-105,113,89,49}, 164));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{92,68,24,6,-16,-38,-13,-75,126,67,60,7,-3,-116,-125,-117,123,74,40,20,-91,-58,-84,-125,115,68,31,56,20,-18,-56,-82,-43,56,67,62,16,-6,-109,-90,-112,96,15,15,29,-4,-57,-77,-55,91,66,52,19,-31}, 25));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{58,-51,-11,-112,-96,91,108,9,29}, 105) + res[0] + "|" + res[1] + "|" + res[2] + "|" + targetCoins);
    }

    private static List<long[]> readServeLuaRanges(int pid) throws Exception {
        List<long[]> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{54,72,37,25,-10,-101}, 25) + pid + com.pp.gossiphub.Guard.d(new byte[]{25,56,21,-29,-63}, 54)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{110,31,-5,-122,-70,-55}, 78))) continue;
                if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{109,5,-27,-23,-111}, 66)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-112,-83,-124,111,79,63,20,-73}, 191)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{103,17,-29,-53,-96,-116,112,14}, 72))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-57,-93,-115,118,118,85,112}, 163)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{8,36,20,-24}, 38)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{92,-2,-44,-86,-106}, 114))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{71,-23,-43,-78}, 105)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{83,-24,-49,-68}, 125)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{63,14,-12,-42,-65,-108}, 94))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{31,-12,-63,-67}, 116)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{26,-4,-42,-66,-99,127,95,44,6,-1,-61,-90,-113}, 118)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-93,-101,111,78,39}, 177))) {
                    continue;
                }
                int sp = line.indexOf(' ');
                int dash = line.indexOf('-');
                if (dash <= 0 || sp <= dash) continue;
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{47,-31,-102}, 115), 6);
                boolean isBareAnon = (toks.length < 6 || toks[5].trim().length() == 0);
                boolean isLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{61,-28,-54,-84,-116,59,109,90,51,34}, 102))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{8,19,-1,-33,-95,-44,97,69,41,9,-42,-59,-90,-118,105,75,32,63}, 83))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{22,13,-27,-59,-89,-46,116,69,48,0,-20}, 77))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{104,51,31,-1,-63,-12,-121,105,70,43,5,-28,-56,-91}, 51))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{60,-18,-64,-91,-109,95}, 103));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{77,-15,-46,-48,-67,-46}, 98) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{4,39,12,-27}, 43), com.pp.gossiphub.Guard.d(new byte[]{-2,-36}, 140));
            java.nio.channels.FileChannel ch = raf.getChannel();
            byte[] buf = new byte[1048576];
            ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);

            long[] sCodeMap = new long[32]; int nCodeMap = 0;
            long[] sPrice = new long[32]; int nPrice = 0;
            long[] sColl = new long[32]; int nColl = 0;
            long[] sSell = new long[32]; int nSell = 0;
            long gold500Ptr = 0L;

            byte[] bCodeMap = com.pp.gossiphub.Guard.d(new byte[]{-20,-1,-42,-86,-104,113,120,53,29,-3,-12,-71,-101,114,90,53,60,-15,-33}, 129).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bPrice = com.pp.gossiphub.Guard.d(new byte[]{-58,-57,-67,-112,119}, 150).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bColl = com.pp.gossiphub.Guard.d(new byte[]{-49,-60,-90,-123,109,68,50,55,-31,-44,-93,-109,100,108}, 140).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bGold500 = com.pp.gossiphub.Guard.d(new byte[]{36,13,-19,-60,-110,-21,-51,44}, 67).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell1 = com.pp.gossiphub.Guard.d(new byte[]{96,55,29,-4,-58,-96,-118,92,89,35,10,-19}, 51).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell2 = com.pp.gossiphub.Guard.d(new byte[]{2,-47,-34,-87,-121,102,64,38,0,-42,-41,-83,-128,103}, 111).getBytes(java.nio.charset.StandardCharsets.US_ASCII);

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
                                        if (cur != null && cur.startsWith(com.pp.gossiphub.Guard.d(new byte[]{58,19,-9,-34,-12}, 93))) {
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
