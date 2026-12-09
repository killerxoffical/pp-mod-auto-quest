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
    private static volatile String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{2,-21,-48,-79,-120,112,119,95,47,30,-12,-56}, 101);
    private static volatile String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-50,-93,-122,36,68,45,21,-31,-64,-93,-126,111,68,51,113,25,-14,-49,-88,-109,105,80,54,4,-9,-37,-95}, 173);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-42,-50,-106,-123,110,92,41,76,-24,-62,-84,-117,108,6,35,5,-22,-50,-92,-124}, 147));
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
            BufferedReader in = new BufferedReader(new InputStreamReader(inStream, com.pp.gossiphub.Guard.d(new byte[]{-115,-93,80,24,108}, 216)));
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) continue;
                String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-8,-65}, 164), -1);
                String cmd = parts[0];
                if (com.pp.gossiphub.Guard.d(new byte[]{20,49,-54,-10}, 69).equals(cmd)) {
                    stopFreeze();
                    stopAutoTap();
                    break;
                } else if (com.pp.gossiphub.Guard.d(new byte[]{41,-36,-20,-112,-73,88,113}, 122).equals(cmd) && parts.length >= 3) {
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
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-103,-93,66,116,23,59}, 216).equals(cmd)) {
                    handleAttach();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{47,-40,-8,-124,-75,79,97,9,34}, 110).equals(cmd)) {
                    handleAutoFind();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-5,-115,-76,67,113}, 169).equals(cmd)) {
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
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-37,-45,-100,-88,95,110,30}, 144));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-8,-119,-88,70}, 171).equals(cmd) && parts.length >= 3) {
                    String skind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{43,-61,-23,-103,-83,80}, 110);
                    handleScan(parts[1], parts[2], skind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-109,-77,93,125,23}, 183).equals(cmd) && parts.length >= 2) {
                    String rkind = parts.length >= 3 ? parts[2] : com.pp.gossiphub.Guard.d(new byte[]{53,-63,-21,-97,-85,82}, 112);
                    handleRefine(parts[1], rkind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-37,-30,-110}, 136).equals(cmd) && parts.length >= 2) {
                    boolean force = parts.length >= 3 && "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{80,122,22,32,-42,-23}, 21);
                    handleSet(parts[1], force, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-19,-104,-88,68,118,28,46,-46,-6}, 190).equals(cmd) && parts.length >= 2) {
                    handleSetLevel(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{85,121,26,39,-57,-19,-112,-68,67}, 23).equals(cmd) && parts.length >= 4) {
                    handleBoostAll(parts[1], parts[2], parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{47,-34,-24,-113,-67,72,116,26,59,-64,-26}, 124).equals(cmd) && parts.length >= 2) {
                    handleServeBoost(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{49,-60,-12,-32,-115,-83,89,126,30}, 98).equals(cmd) && parts.length >= 2) {
                    try {
                        int ms = Integer.parseInt(parts[1].trim());
                        tapMs = Math.max(150, Math.min(1200, ms));
                        emit(com.pp.gossiphub.Guard.d(new byte[]{-31,-127,-76,115}, 178) + tapMs);
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{98,17,39,-60,-6,-6}, 36).equals(cmd) && parts.length >= 3) {
                    boolean on = "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-124,-82,-70,76,122,5}, 193);
                    handleFreeze(parts[1], on, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{61,-61,-5,-97,-71}, 109).equals(cmd) && parts.length >= 5) {
                    try {
                        popL = Integer.parseInt(parts[1].trim());
                        popT = Integer.parseInt(parts[2].trim());
                        popR = Integer.parseInt(parts[3].trim());
                        popB = Integer.parseInt(parts[4].trim());
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-54,-1,-99,-89,83,103,21}, 139).equals(cmd) && parts.length >= 6) {
                    handleAutoTap(parts[1], parts[2], parts[3], parts[4], parts[5]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{115,4,36,-64,-6,-116,-68}, 50).equals(cmd) && parts.length >= 4) {
                    handleAutoTap(parts[1], parts[2], com.pp.gossiphub.Guard.d(new byte[]{15,101,68}, 54), com.pp.gossiphub.Guard.d(new byte[]{107,79,-88,-121}, 90), parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{18,52,48,-50,-30,-99,-82,78,118,12,54,-58}, 65).equals(cmd)) {
                    stopAutoTap();
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-57,-15,-72,-45}, 134));
                } else {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-8,-96,-82,116,82,54,24,-31,-37,-12,-112,125,92,61,14,-32,-55}, 189));
                }
            }
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-10,-82}, 179) + t.getMessage());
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
            return new String(b, 0, end, com.pp.gossiphub.Guard.d(new byte[]{118,22,39,-83,-89}, 35)).trim();
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    private static boolean isRocketHit() {
        return com.pp.gossiphub.Guard.d(new byte[]{79,51,24,-15,-36,-84,-97,127,65}, 61).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-73,-100,127,31,34,0,-19,-58,-87,-97,36,65,33,19}, 212).equals(activeGamePkg);
    }

    private static boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{76,38,12,-29,-40,-87,-101,125,78,53,0,-10}, 47).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-29,-16,-45,-13,-82,122,67,30,25,-6,-33,-69,-109,61,113,57,17,-32,-35,-114,-98,126,67,58,13,-11}, 128).equals(activeGamePkg);
    }

    private static boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{62,14,-30,-54,-83,-105,122,95,59,17,-31}, 93).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{66,47,50,80,-16,-59,-88,-114,124,74,46,2,-12,-45,-3,-111,99,73,63,26,-30,-63,-94,-124,108,90}, 33).equals(activeGamePkg);
    }

    private static boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-31,-39,-95,-124,108,65}, 145).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{1,-18,-51,-111,-82,-108,114,21,48,24,-11}, 98).equals(activeGamePkg);
    }

    private static boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{78,59,9,-32,-55,-85,-128,108,85,47}, 42).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-28,-55,-88,-54,100,67,44,5,81,-6,-49,-67,-100,117,87,60,24,-31,-37}, 135).equals(activeGamePkg);
    }

    private static boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{94,41,17,-29,-51,-85,-113,102}, 41).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-104,118,83,120,20,-19,-34,-4,-122,124,92}, 125).equals(activeGamePkg);
    }

    private static boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-36,-75,-118,107,94,38,29,-11,-63,-80,-98,98}, 187).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-94,-113,-110,48,80,57,9,-3,-36,-65,-106,123,80,39,93,-11,-34,-93,-100,103,93,36,10,-8,-53,-89,-107}, 193).equals(activeGamePkg);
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
        if (isGossipMode()) return 200;
        return 150;
    }

    private static String activeGameLabel() {
        if (isRocketHit()) return com.pp.gossiphub.Guard.d(new byte[]{-62,-64,-83,-122,105,95,106,33,-31,-45}, 144);
        if (isCcMode()) return com.pp.gossiphub.Guard.d(new byte[]{-51,-59,-83,-124,121,9,11,21,-13,-52,-73,-122,112}, 142);
        if (isCmtMode()) return com.pp.gossiphub.Guard.d(new byte[]{-127,-109,121,111,74,50,92,-42,-45,-73,-99,101,22,1,13,-16,-35,-66,-98}, 194);
        if (isPinJamMode()) return com.pp.gossiphub.Guard.d(new byte[]{-62,-40,-66,-49,68,76,33}, 146);
        if (isDragonDownMode()) return com.pp.gossiphub.Guard.d(new byte[]{44,-11,-57,-94,-117,109,2,5,15,8,-16}, 104);
        if (isWaveholdMode()) return com.pp.gossiphub.Guard.d(new byte[]{-25,-82,-104,104,68,36,6,-19,-110,-117,-121,118,80,99,49,-11,-63,-47,-70}, 176);
        if (isGossipMode()) return com.pp.gossiphub.Guard.d(new byte[]{113,58,7,-32,-37,-95,-48,71,79,63,14,-28,-40}, 54);
        return activeGameId.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-38,-35,-74,-97}, 157) : activeGameId;
    }

    private static boolean findTargetProcess() {
        File procDir = new File(com.pp.gossiphub.Guard.d(new byte[]{111,47,12,-14,-33}, 64));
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
            File cmdFile = new File(e, com.pp.gossiphub.Guard.d(new byte[]{64,47,5,-20,-10,-48,-72}, 35));
            if (!cmdFile.exists()) continue;
            String cmd = readCmdline(cmdFile);
            if (singleProc) {
                if (activeGamePkg.equals(cmd)
                        || (isRocketHit() && com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,32,30,-13,-60,-85,-103,34,67,35,29}, 214).equals(cmd))
                        || (isCcMode() && com.pp.gossiphub.Guard.d(new byte[]{-78,-97,98,0,31,13,-14,-19,-88,-123,110,72,34,74,-64,-54,-96,-113,-116,93,79,41,18,-23,-36,-86}, 209).equals(cmd))
                        || (isCmtMode() && com.pp.gossiphub.Guard.d(new byte[]{-13,-64,-93,-61,97,82,57,29,-19,-43,-65,-111,101,68,108,2,-14,-26,-50,-87,-109,118,83,55,29,-27}, 144).equals(cmd))
                        || (isPinJamMode() && com.pp.gossiphub.Guard.d(new byte[]{48,29,-4,-98,-65,-121,99,2,33,11,-28}, 83).equals(cmd))
                        || (isDragonDownMode() && com.pp.gossiphub.Guard.d(new byte[]{-42,-69,-98,60,86,49,2,-21,-125,-88,-103,107,78,39,9,-30,-54,-77,-115}, 181).equals(cmd))
                        || (isWaveholdMode() && com.pp.gossiphub.Guard.d(new byte[]{24,-11,-44,-10,-106,120,81,122,18,-21,-36,-2,-104,98,94}, 123).equals(cmd))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                }
            } else {
                if (com.pp.gossiphub.Guard.d(new byte[]{16,-3,-36,-2,-126,107,95,43,14,-19,-56,-91,-126,117,11,35,12,-15,-46,-87,-81,-106,124,78,57,21,-21,-126,-112,-105,120,81}, 115).equals(cmd)
                        || (cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{56,17,-18,-49,-78,-118,113,89,37,20,-6,-58}, 95)) && cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{12,18,21,-2,-41}, 54)))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-84,-123,-115,121,88,59,26,-9,-36,-85,-39,113,90,39,0,-5,-63,-72,-114,124,79,35,25}, 69).equals(cmd) || cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{-8,-47,-82,-113,114,74,49,25,-27,-44,-70,-122}, 159))) {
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{39,-3}, 98) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{11,35,26,-88,-55,-87,-111,36,81,55,15,-18,-10,-48,-70}, 43));
                return;
            }
            if (singleProc || targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{121,37,-32,-51,-38}, 67)) || attempt == 4) {
                break;
            }
            try { Thread.sleep(350); } catch (InterruptedException ignored) { break; }
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{-26,-87}, 182) + targetPid + "|" + targetProcName);
    }

    private static boolean ensureAttached() {
        if (isScannerGame()) {
            if (targetPid > 0 && new File(com.pp.gossiphub.Guard.d(new byte[]{-97,-65,-100,98,79,100}, 176) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-81,-14,-33,-83,-113}, 128)).exists()) {
                return true;
            }
        } else if (targetPid > 0 && targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-90,-4,-69,-108,125}, 156)) && new File(com.pp.gossiphub.Guard.d(new byte[]{-127,-67,-98,100,73,102}, 174) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{58,89,50,2,-30}, 21)).exists()) {
            return true;
        }
        int prevPid = targetPid;
        boolean ok = findTargetProcess();
        if (ok && targetPid != prevPid) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{16,35}, 64) + targetPid + "|" + targetProcName);
        }
        return ok;
    }

    private static List<long[]> readWritableRanges(int pid, boolean strictHeapOnly) throws Exception {
        List<long[]> out = new ArrayList<>();
        List<long[]> anonFallback = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-83,-47,-78,-80,-99,50}, 130) + pid + com.pp.gossiphub.Guard.d(new byte[]{-66,-35,-82,-98,126}, 145)));
        String line;
        while ((line = br.readLine()) != null) {
            if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{-107,-90,-124,63,65,112}, 181))) continue;
            if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{108,6,-28,-42,-112}, 67)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-117,-80,-101,114,84,90,51,82}, 164)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{62,70,42,0,-23,-61,-71,-59}, 17))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-10,-48,-68,-103,103,70,97}, 146)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-126,114,74}, 196)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-26,-120,98,64,60}, 200))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-35,-87,-114}, 157)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{80,-23,-56,-67}, 126)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-88,-101,111,75,32,9}, 201))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{94,51,0,-2}, 53)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-54,-84,-122,110,77,47,15,28,-10,-49,-77,-106,127}, 166)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{72,65,37,17,-20,-59}, 19))) {
                continue;
            }
            boolean isNamedLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{34,-7,-39,-71,-101,46,95,59,19,-13,-16,-93,-116,96,71,37,10,-43}, 121))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-98,-123,109,77,47,90,50,-5,-48,-125}, 197))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{116,47,3,-29,-59,-16,-102,107,82,34,10}, 47))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-113,-110,124,94,62,85,-28,-56,-95,-118,102,69,39,4}, 212));
            if (!isNamedLuaHeap) {
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{96,40,81}, 60), 6);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-7,-89,-67,118,75,36,31,-27,-108,-101,-109,99,82,32,28,-83,-59,-72,-54,103,71,51,70,-9,-47,-83,-116,104,78,88}, 188));
            return;
        }
        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            RandomAccessFile memProbe = null;
            try {
                memProbe = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{116,10,-21,-41,-76,-39}, 91) + pid + com.pp.gossiphub.Guard.d(new byte[]{61,92,53,2}, 18), com.pp.gossiphub.Guard.d(new byte[]{-42,-76}, 164));
            } catch (Throwable permEx) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-46,-54,-121,-101,124,70,126,38,-62,-114,-97,-125,100,94,105,26,-30,-41,-80,-115,113,71,37,64,87,-22,-56,-82,-107,58,107,55,24,-30,-107,-101,-67,50,88,62,79,-40,-32,-20,-72,111,93,60,14,-24,-62,-73,-54}, 151));
                return;
            } finally {
                if (memProbe != null) try { memProbe.close(); } catch (Throwable ignored) {}
            }
            final List<long[]> ranges = readWritableRanges(pid, true);
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-34,-58,-105,-105,55,68,48,21,-9,-45,-77,-100,106,14,32,9,-26,-59,-69,-111,39,95,32,16}, 155));
                return;
            }

            final byte[] bEnergy = com.pp.gossiphub.Guard.d(new byte[]{-24,-62,-82,-104,110,81}, 141).getBytes(com.pp.gossiphub.Guard.d(new byte[]{58,-55,-6,-111,-66}, 123));
            final byte[] bEnergyVal = com.pp.gossiphub.Guard.d(new byte[]{59,19,-7,-55,-67,-128,78,86,58,0,-15}, 94).getBytes(com.pp.gossiphub.Guard.d(new byte[]{91,106,27,62,-33}, 26));
            final byte[] bLastEnergy = com.pp.gossiphub.Guard.d(new byte[]{83,2,16,-6,-55,-83,-67,121,83,39,19,-22}, 62).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-59,-16,-127,-88,73}, 132));
            final byte[] bMValue = com.pp.gossiphub.Guard.d(new byte[]{33,52,-4,-56,-92,-110,99}, 76).getBytes(com.pp.gossiphub.Guard.d(new byte[]{119,6,55,-38,-5}, 54));
            final byte[] bAnimTo = com.pp.gossiphub.Guard.d(new byte[]{48,35,-14,-18,-68,-128,99,119,59,29,-2,-45,-91,-103,96,64,25,3}, 93).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-31,-20,-99,-76,85}, 160));
            final byte[] bPropType = com.pp.gossiphub.Guard.d(new byte[]{-87,-69,120,70,56,2,-12,-47,-67,-73,123,81,37}, 204).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-24,-101,-92,79,108}, 169));
            final byte[] bGold = com.pp.gossiphub.Guard.d(new byte[]{17,-6,-40,-73}, 118).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-31,-20,-99,-76,85}, 160));
            final byte[] bGd = com.pp.gossiphub.Guard.d(new byte[]{124,94}, 27).getBytes(com.pp.gossiphub.Guard.d(new byte[]{50,-63,-14,-103,-90}, 115));
            final byte[] bGem = com.pp.gossiphub.Guard.d(new byte[]{-7,-40,-79}, 158).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-24,-101,-92,79,108}, 169));
            final byte[] bFgem = com.pp.gossiphub.Guard.d(new byte[]{-40,-70,-103,118}, 190).getBytes(com.pp.gossiphub.Guard.d(new byte[]{20,39,-48,-5,-104}, 85));
            final byte[] bGemGive = com.pp.gossiphub.Guard.d(new byte[]{60,31,-12,-25,-112,-97,99,81}, 91).getBytes(com.pp.gossiphub.Guard.d(new byte[]{122,9,58,-47,-2}, 59));
            final byte[] bGemBuy = com.pp.gossiphub.Guard.d(new byte[]{-82,-115,106,121,7,17,-6}, 201).getBytes(com.pp.gossiphub.Guard.d(new byte[]{97,108,29,52,-43}, 32));
            final byte[] bGoldGive = com.pp.gossiphub.Guard.d(new byte[]{-42,-65,-125,106,114,11,2,-4,-52}, 177).getBytes(com.pp.gossiphub.Guard.d(new byte[]{1,12,61,-44,-11}, 64));
            final byte[] bGoldBuy = com.pp.gossiphub.Guard.d(new byte[]{-2,-41,-69,-110,74,118,38,11}, 153).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-1,-114,-65,82,115}, 190));
            final byte[] bValueKey = com.pp.gossiphub.Guard.d(new byte[]{-25,-47,-93,-101,104}, 145).getBytes(com.pp.gossiphub.Guard.d(new byte[]{86,101,22,61,-38}, 23));

            final byte[] bLevel = com.pp.gossiphub.Guard.d(new byte[]{-62,-88,-102,110,70}, 174).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-9,-122,-73,90,123}, 182));
            final byte[] bUserLevel = com.pp.gossiphub.Guard.d(new byte[]{-62,-91,-112,102,127,55,7,-11,-61}, 183).getBytes(com.pp.gossiphub.Guard.d(new byte[]{42,-39,-22,-127,-82}, 107));
            final byte[] bExp = com.pp.gossiphub.Guard.d(new byte[]{-94,-98,117}, 199).getBytes(com.pp.gossiphub.Guard.d(new byte[]{80,99,12,39,-60}, 17));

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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-118,-76,-111,109,66,111}, 165) + pid + com.pp.gossiphub.Guard.d(new byte[]{-25,-118,99,72}, 200), "r");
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{123,3,-32,-34,-77,-64}, 84) + pid + com.pp.gossiphub.Guard.d(new byte[]{66,-31,-50,-89}, 109), "r");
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{17,41,-14,-99,-80}, 80) + ms + com.pp.gossiphub.Guard.d(new byte[]{110,1,44,95,-14,-99,-80,-37,118,25,52,86,-6}, 18) + getGameMaxLevel());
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
            String coinsStr = (refGold >= 0) ? String.valueOf(refGold) : com.pp.gossiphub.Guard.d(new byte[]{18,115}, 63);
            String gemsStr = (refGem >= 0) ? String.valueOf(refGem) : com.pp.gossiphub.Guard.d(new byte[]{113,86}, 92);
            emit(com.pp.gossiphub.Guard.d(new byte[]{6,32,-7}, 71) + hitCount + "|" + ms + "|" + enStr + "|" + coinsStr + "|" + gemsStr + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{52,-20}, 113) + t.getMessage());
        }
    }

    private static File rocketHitPrefsFile() {
        File p1 = new File(com.pp.gossiphub.Guard.d(new byte[]{64,-22,-52,-72,-118,37,77,41,19,-25,-118,-89,-116,111,15,50,48,29,-10,-39,-81,-44,113,81,35,89,-26,-36,-78,-128,116,84,16,30,-1,-55,-83,-103,38,75,40,11,-85,-42,-84,-127,106,69,75,112,21,-11,-49,-12,-113,42,25,38,25,-11,-54,-73,-125,96,93,43,11,-1,-123,-78,-124,100}, 111));
        if (p1.exists()) return p1;
        return new File(com.pp.gossiphub.Guard.d(new byte[]{92,-10,-48,-92,-114,33,88,63,14,-8,-122,-8,-56,101,74,41,77,-16,-50,-93,-76,-101,105,18,51,19,-19,-105,-92,-98,116,70,54,22,-50,-64,-67,-117,107,95,100,9,-26,-59,-23,-108,106,71,40,7,-11,-114,-41,-73,-119,50,77,104,87,-24,-37,-73,-116,113,65,34,3,-11,-55,-67,-61,116,70,38}, 115));
    }

    private static int readIntPrefFromXml(String xml, String key, int defVal) {
        if (xml == null || key == null) return defVal;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{83,-25,-61,-72,-73,121,2,38,6,-21,-64,-7,-63}, 111) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{48,109,35,68,-8,-52,-96,-98,111,20,106,79,-85,-102,-104,-121,41,8,98,3,13,-73,-109,-28,-60}, 18))
                    .matcher(xml);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Throwable ignored) {}
        return defVal;
    }

    private static String upsertIntPrefXml(String xml, String key, int val) {
        if (xml == null || xml.trim().isEmpty()) {
            xml = com.pp.gossiphub.Guard.d(new byte[]{-87,-117,-85,-97,125,16,57,11,-1,-33,-94,-123,103,21,96,87,-85,-108,-28,-62,100,78,92,49,25,-11,-43,-67,-60,63,66,34,19,-71,-117,-11,-47,99,91,47,3,-24,-54,-90,-122,102,66,123,66,-3,-58,-79,-58,32,32,0,87,64,-10,-37,-87,-58,29,10,122,25,-14,-62,-17,-6}, 149);
        }
        String entry = com.pp.gossiphub.Guard.d(new byte[]{-23,-56,39,6,121,13,-19,-42,-31,-114,-98,115,88,97,89}, 201) + key + com.pp.gossiphub.Guard.d(new byte[]{-88,-119,-66,-122,106,80,33,94,-96}, 138) + val + com.pp.gossiphub.Guard.d(new byte[]{-28,-59,43,29}, 198);
        String pat = com.pp.gossiphub.Guard.d(new byte[]{-127,-75,-107,110,101,43,92,-8,-44,-71,-106,47,19}, 189) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{1,30,18,-85,-23,-33,-79,-119,126,7,123,85,-88,-22,-79,-33,49,110,34,90,-96,-111,-13}, 35);
        if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
            return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
        }
        int idx = xml.lastIndexOf(com.pp.gossiphub.Guard.d(new byte[]{-8,-52,111,64,48,97}, 196));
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
            return new String(buf, 0, n, com.pp.gossiphub.Guard.d(new byte[]{123,25,42,-90,-110}, 46));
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
                File dataDir = new File(com.pp.gossiphub.Guard.d(new byte[]{77,-27,-63,-53,-65,-46,120,90,46,24,-73,-44,-71,-104,58,65,61,18,-5,-54,-70,-61,100,66,62}, 98));
                if (!dataDir.exists()) return false;
                dir.mkdirs();
            }
            String xml = readFileUtf8(f);
            if (setCoins >= 0) {
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{60,-44,-10,-111,-94,75,126,19,63,-59,-3,-119,-85,89,102,11,42,-52,-14}, 115), setCoins);
            }
            if (setStage >= 1) {
                int bossNext = ((setStage + 4) / 5) * 5;
                if (bossNext < setStage) bossNext = setStage + 5;
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{114,26,60,-37,-12,-99,-92,73,102,21,37,-41,-11,-113,-95,65,127,1,42,-58,-10,-124,-94,80,96,8}, 61), setStage);
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-47,-5,-101,-70,87,124,11,40,-59,-12,-126,-74,86,110,18,32,-35,-2,-109,-65,75,123,15,34,-46,-6,-118,-84,80,108,1,19,33,-47,-7,-115,-65,85}, 158), bossNext);
                int curWins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{32,-29,-49,-76,-119,121,125,32,6,-12}, 112), 0);
                if (curWins < setStage - 1) {
                    xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{21,8,-30,-37,-92,-110,-88,119,83,47}, 69), setStage - 1);
                }
            }
            String path = f.getAbsolutePath();
            String pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-80,-38,-68,-120,122,21,61,25,-29,-41,-6,-105,124,95,127,2,-32,-51,-90,-119,127,4,33,1,-13}, 159);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                fos.write(xml.getBytes(com.pp.gossiphub.Guard.d(new byte[]{126,30,47,-91,-97}, 43)));
            }
            String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{27,36,-56,-106,-18,-63,123,83,39,17,-92,-114,-95,-63,37,106,4,120,27,-69}, 78) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{64,77,-96,-110,-72,-98,108,22,54,2,-6,-39,-3,-56,50}, 96)
                    + com.pp.gossiphub.Guard.d(new byte[]{123,31,115,19,-68,-103,-2,-84,81,115,116,85,-55,-109,-12,-41,48,76,38,2,-5,-59,-22,-51,93,110,2,69}, 32) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{31,60,6,-20,-34,-82,-114,86,88,53,3,-29,-41,-29}, 48) + path + com.pp.gossiphub.Guard.d(new byte[]{-67,-123}, 134)
                    + com.pp.gossiphub.Guard.d(new byte[]{-57,-85,-113,110,68,31,105,74,-83,-101}, 164) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{59,64,58,16,-30,-54,-86,-78,124,89,47,15,-5,-100,-26,-122,108,78,45,5,-96,-87,-120,-19,-36}, 20) + path;
            Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-59,-67}, 182), com.pp.gossiphub.Guard.d(new byte[]{-101,-74}, 182), fixCmd });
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
        if (com.pp.gossiphub.Guard.d(new byte[]{123,80,52,27,-19}, 29).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{88,-73,-106,-11,-56,117,94,62,17,-5,-114,-93,-115,102,79,116,74}, 120) + key + com.pp.gossiphub.Guard.d(new byte[]{95,-68,-51,-69,-107,109,82,107,87}, 125) + formatNum(dVal) + com.pp.gossiphub.Guard.d(new byte[]{75,-88,-120,-8}, 105);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{77,-10,-61,-95,-116,120,119,57,66,-26,-58,-85,-128,57,1}, 113) + qKey + com.pp.gossiphub.Guard.d(new byte[]{-112,-115,-125,36,88,44,0,-2,-49,-12,-54,92,120,103,57,-87,-128,-99,-109,-43,49,2,98}, 178);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-54,-86,-118,100}, 166).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{-107,-12,-45,50,13,60,0,-32,-54,-20,-123,107,68,45,90,-92}, 181) + key + com.pp.gossiphub.Guard.d(new byte[]{-23,-54,127,73,43,19,-32,-103,-31}, 203) + iv + com.pp.gossiphub.Guard.d(new byte[]{-24,-55,39,25}, 202);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{113,0,-28,-60,-82,-76,116,13,43,5,-18,-57,-4,-62}, 77) + qKey + com.pp.gossiphub.Guard.d(new byte[]{105,54,-6,-125,-79,-121,105,81,38,95,-93,-5,-31,-4,-96,54,25,6,10,-78,-104,-23,-53}, 75);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-2,-40,-71}, 141).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{94,-14,-44,-51,-73,-109,123,27,52,24,-11,-46,-21,-41}, 98) + key + com.pp.gossiphub.Guard.d(new byte[]{97,92}, 67) + iv + com.pp.gossiphub.Guard.d(new byte[]{-15,-61,120,94,59,1,-23,-63,-5}, 205);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{-97,-79,-107,114,118,80,58,32,-24,-111,-73,-103,122,83,104,86}, 163) + qKey + com.pp.gossiphub.Guard.d(new byte[]{112,42,-50,-111,-109,-57,50,112,20,85,-43,-115,-6,-54,119,87,48,8,-18,-8,-128}, 82);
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
                    if (com.pp.gossiphub.Guard.d(new byte[]{34,20,-23,-53}, 72).equals(pt.valType)) {
                        String pat = com.pp.gossiphub.Guard.d(new byte[]{24,109}, 48) + java.util.regex.Pattern.quote(pt.keyName) + com.pp.gossiphub.Guard.d(new byte[]{81,-50,-62,-6,-43,82,94,102,66,-94,-124,-9,-68,54,8,125,62,-87,-119,-1,-27,-94,51,103,107,87,-96,-27,-4,-33,42,29}, 115);
                        String numTxt = (Math.abs(dVal - Math.round(dVal)) < 0.0001 ? String.valueOf(Math.round(dVal)) : String.valueOf(dVal));
                        String next = updated.replaceAll(pat, com.pp.gossiphub.Guard.d(new byte[]{-97,-21}, 187) + numTxt);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    } else {
                        String next = upsertPrefXmlAuto(updated, pt.keyName, pt.valType, dVal);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    }
                }
                if (hitsInFile > 0) {
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                        fos.write(updated.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-127,-89,84,28,104}, 212)));
                    }
                    String baseDir = com.pp.gossiphub.Guard.d(new byte[]{76,-26,-64,-76,-66,-47,121,93,47,27,-74}, 99) + pkgDir;
                    if (!new File(baseDir).exists()) baseDir = com.pp.gossiphub.Guard.d(new byte[]{62,84,46,26,-20,-125,-66,-103,108,90,104,86,-86}, 17) + pkgDir;
                    String parentDir = f.getParent();
                    String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{-110,-81,65,25,103,74,-14,-44,-34,-86,-35,49,88,122,92,-19,-115,-13,-110,52}, 199) + baseDir + com.pp.gossiphub.Guard.d(new byte[]{113,66,-79,-127,-87,-119,125,5,39,29,-21,-54,-20,-33,35}, 81)
                            + com.pp.gossiphub.Guard.d(new byte[]{109,117,89,-3,-110,-13,-44,90,103,9,78,-85,-9,-23,-50,33,6,38,12,-20,-43,-81,-64,-37,75,116,24,91,-72}, 54) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{-14,-49,44}, 208) + f.getAbsolutePath() + com.pp.gossiphub.Guard.d(new byte[]{82,-76,-114}, 112)
                            + com.pp.gossiphub.Guard.d(new byte[]{74,32,10,-23,-63,-28,-44,53,16,96,125}, 41) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{52,14,116,16,-6,-36,-65,-117,46,27,122,91,-86,-117}, 22) + f.getAbsolutePath() + "\"";
                    Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{33,25}, 82), com.pp.gossiphub.Guard.d(new byte[]{68,-21}, 105), fixCmd });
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
        int coins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-21,-123,-91,64,109,122,13,34,-56,-12,-114,-72,84,104,21,58,-35,-3,-127}, 164), 0);
        int stage = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-24,-128,-94,69,110,7,50,-33,-52,-1,-117,-71,95,101,23,55,-59,-5,-108,-72,76,126,20,38,-54,-30}, 167), 1);
        int wins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-120,-101,119,76,49,1,-59,-40,-66,-100}, 216), 0);
        int rockets = 0;

        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
        File rf = rocketHitPrefsFile();
        if (rf.exists()) {
            prefGoldTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{63,-55,-23,-116,-95,78,121,22,60,-56,-14,-124,-88,92,97,14,41,49,-51}, 112), com.pp.gossiphub.Guard.d(new byte[]{-39,-95,-102}, 176), coins));
            prefLevelTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{125,23,55,-50,-29,-120,-65,84,121,8,62,-62,-30,-102,-86,76,112,12,33,51,-63,-15,-103,-83,95,117}, 50), com.pp.gossiphub.Guard.d(new byte[]{81,57,2}, 56), stage));
            java.util.regex.Matcher rm = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{-82,-40,-66,-101,82,94,103,5,-21,-60,-83,-38,36,13,31,61,-96,-4,-21,-10,-36,65,79,112,12,-8,-44,-94,-109,40,22,123,95,-82,-20,-85,-59,36,14}, 146))
                    .matcher(xml);
            while (rm.find()) {
                String kn = rm.group(1);
                String low = kn.toLowerCase(java.util.Locale.US);
                int kv = 0;
                try { kv = Integer.parseInt(rm.group(2)); } catch (Throwable ignored) {}
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{96,94,51,4,-21,-39}, 18)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{30,-13,-48,-77}, 127)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{85,62,5,-26,-35,-65,-105}, 56)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{20,-32,-40,-65,-105,101}, 118)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{60,6,-30,-40}, 79))) {
                    if (kv > rockets) rockets = kv;
                    prefGemTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{67,39,28}, 42), kv));
                } else if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{118,91,33}, 27)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{11,-29,-45,-95,-113}, 103)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{34,4,-18,-55,-88}, 81))) && kv >= 10 && kv <= 1000) {
                    dynamicMaxLevelHint = kv;
                } else if ((low.contains(com.pp.gossiphub.Guard.d(new byte[]{38,28,-3,-33,-84,-123,104,72}, 83)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{29,-11,-39,-85,-127}, 113)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{108,74,60,27,-2}, 31))))) {
                    prefLevelTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{122,92,37}, 19), kv));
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{112,14,-17,-45,-72,-43}, 95) + pid + com.pp.gossiphub.Guard.d(new byte[]{87,-6,-45,-72}, 120), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{-121,-93,120}, 198) + Math.max(hitCount, levelCount) + "|" + ms + "|" + stage + "|" + coins + "|" + rockets + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void classifyPrefKey(File f, String keyName, String valType, double dv,
            double[] bestVals /* [coins, fuel, gem, lv] */) {
        if (Double.isNaN(dv) || Double.isInfinite(dv) || dv < 0 || dv > 1e12) return;
        String kn = keyName.toLowerCase(java.util.Locale.US);
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{17,-19,-50,-89,-110,116,126,83,45}, 101)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-12,-10,-45,-72}, 128)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-95,-109,103,71,58,29,-1}, 215)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-75,-86,-105,121}, 192))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{30,-31,-61,-78,-115}, 105)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-3,-47,-70,-107,121,68}, 149)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{77,74,42,24}, 32)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{14,-13,-50,-76,-99}, 125))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{25,-26,-63,-72,-109}, 116)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{39,25,-19,-36,-84}, 81)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-88,-123,103,91,34,8,-15}, 203)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{93,61,8,-27}, 58))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-43,-69,-125,99,91,34,12,-7,-59,-87,-127}, 179)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{12,-5,-50,-81,-110,117,87}, 127)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-44,-80,-112,125,68,62,27}, 181))) {
            return;
        }
        if ((kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-40,-96,-101,115,67,49,31}, 154)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{77,94,38,34,-16,-34,-84,-100,116}, 32)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{71,61,5,-15,-61,-94,-120,122,78,38}, 51))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-119,113,69,47,61,-19,-59,-55,-69,-111}, 199)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{31,-16,-56,-68,-102,108,75,46}, 114)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-46,-88,-102,118,74,44,22,-15,-48}, 158)))
                && dv >= 5 && dv <= 1000) {
            dynamicMaxLevelHint = (int) Math.round(dv);
            return;
        }
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{13,-30,-59,-91}, 110)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-57,-94,-111,105}, 164)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{28,-1,-63,-85,-108}, 113)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{113,90,56,23}, 22))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-78,-114,98,76,34,8,-17}, 208)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{92,56,26,-7,-43,-95}, 56)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{113,67,53,11,-25,-39}, 18)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{21,-32,-58,-95,-105,127,83,54}, 118))) {
            prefGoldTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[0]) bestVals[0] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-5,-55,-66,-106}, 157)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-87}, 156)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{66,40,0,-10,-60,-69}, 39)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{47,14,-24,-34,-67}, 92))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-8,-56,-79,-128,118}, 136)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{74,44,22,-5,-36,-70,-110}, 57)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{20,-7,-34,-67}, 117))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{45,9,25,-5}, 65)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-93,-121,123,73,56}, 207)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-39,-75,-114,124,89}, 177)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{19,-21,-49,-77}, 99))) {
            prefEnTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[1]) bestVals[1] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-81,-125,100,89,61}, 205)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-63,-89,-103,126,68}, 175)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-61,-88}, 135)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{90,52,29,-10,-43,-73,-100}, 62))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-51,-89,-114,104,90,54}, 160)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{103,93,58,21,-31}, 19)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{4,-26,-51,-90,-119,127}, 112)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{29,-31,-50,-89,-114,126}, 111))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{2,16,-15,-50,-88,-98,104}, 96)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{11,-28,-61,-83,-121,117}, 102)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{91,47,19,-29,-62,-81,-121}, 40)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-15,-51,-90,-114}, 132)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{125,91,63,23}, 21))) {
            prefGemTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[2]) bestVals[2] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-15,-39,-83,-97,117}, 157)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-67,-103,109,76,47}, 206)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-42,-96,-112}, 152)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{85,33,3,-23}, 47))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{41,2,-30,-61,-71}, 79)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-48,-66,-124}, 146)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-92,-108,119,88}, 183)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-87,-79,-101}, 161))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{1,-3,-34,-66,-109,100,75,41,0,-18,-36,-84,-124}, 116)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{95,46,8,-21,-35,-71,-126,121,81,37,23,-3}, 60))) {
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
        if (isCmtMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-124,38,74,63,22,-16,-58,-80,-104,116,126,89,115,31,-23,-61,-87,-116,120,91,60,26,-10,-64}, 171);
        else if (isCcMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{126,83,54,84,-53,-39,-82,-79,116,89,58,28,-10,-98,-116,-122,108,67,56,41,-5,-35,-82,-107,96,86}, 29);
        else if (isPinJamMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{53,26,-7,-99,-94,-104,126,1,36,12,-31}, 86);
        else if (isDragonDownMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-90,-117,110,12,38,1,18,-5,-109,-72,-119,123,94,55,25,-14,-38,-93,-99}, 197);
        else if (isWaveholdMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-124,38,70,40,1,-86,-62,-69,-116,46,104,82,46}, 171);

        File baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{-105,-77,-105,97,85,124,22,-16,-60,-82,-63}, 184) + pkgDir);
        if (!baseData.exists()) baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{15,91,63,9,-3,-108,-81,-118,125,69,121,69,-69}, 32) + pkgDir);

        File prefsDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{11,-1,-41,-89,-111,119,109,33,2,-22,-56,-66}, 120));
        File[] pFiles = prefsDir.listFiles();
        if (pFiles != null) {
            for (File f : pFiles) {
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (!fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{11,60,14,-18}, 37)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{11,-26,-39}, 108)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{64,44,22,-26,-64,-96,-109,-102}, 38))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{40,24,-9,-54,-86,-110,106,76}, 73)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{43,13,-24,-49,-85,-121,104,77}, 77)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-50,-86,-128,99,73}, 175))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-68,-101,121,79,36,30,-29,-41}, 173)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{105,85,51,13,-31,-24,-72,-102,96,90,52,24,-13,-50,-70,-124,99,69,57}, 28))) continue;
                String xml = readFileUtf8(f);
                java.util.regex.Matcher mi = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-109,-26,-124,98,95,54,5,-25,-55,-95,-103,98,79,45,0,-12,-74,-30,-82,-41,117,91,52,29,-86,-108,-3,-81,77,16,12,91,-90,-116,-111,-97,32,92,40,4,-14,-61,-8,-58,43,15,126,59,79,-77,-124,-127,-48,50,6,98,43,-72,-18,-28,-34,43,108,123,70,-79,-124,-18}, 175))
                        .matcher(xml);
                while (mi.find()) {
                    try {
                        classifyPrefKey(f, mi.group(2), mi.group(1), Double.parseDouble(mi.group(3)), bestVals);
                    } catch (Throwable ignored) {}
                }
                java.util.regex.Matcher ms = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{73,-25,-57,-96,-104,126,72,18,30,-89,-59,-85,-124,109,26,100,77,-33,-3,-32,-68,43,54,28,6,34,-91,-25,-13,-58,63,27,106,47,-93,-97,-24,-83,36,6,114,86,-41,-124,-110,-40,42,31,24,79,-86,-99,-24,-36,-48,109,73,46,18,-12,-34,-26}, 117))
                        .matcher(xml);
                while (ms.find()) {
                    try {
                        classifyPrefKey(f, ms.group(1), com.pp.gossiphub.Guard.d(new byte[]{20,-14,-41}, 103), Double.parseDouble(ms.group(2)), bestVals);
                    } catch (Throwable ignored) {}
                }
            }
        }

        // Also scan JSON/XML/ES3/text save files inside /files/
        File filesDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{46,14,-22,-64,-73}, 72));
        File[] fList = filesDir.listFiles();
        if (fList != null) {
            for (File f : fList) {
                if (!f.isFile() || f.length() <= 2 || f.length() > 512L * 1024L) continue;
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-96,-124,53,69,53,20}, 201)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-29,-19,-33,-82,-108}, 128)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-42,-80,-114,104,90,54,21,-7,-61,-65,-102,122}, 191))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{49,31,-2,-63,-93,-99,99,71}, 80)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{26,-14,-56,-68,-102,118,69,48}, 124))) continue;
                if (!(fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{101,0,-6,-57,-87}, 75)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-27,-103,104,94}, 203)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{99,8,-22,-34}, 77)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-71,-45,-90,-57}, 151)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{82,-17,-62,-83}, 124)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{48,69,49,23}, 30)))) {
                    continue;
                }
                String raw = readFileUtf8(f);
                java.util.regex.Matcher mj = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-74,-101,-119,-80,61,117,47,64,-10,-101,-25,-48,87,9,107,56,-1,-111,-18,-43,56,98,23,127,32,-24,-112,-29,-92,100,28,125,89,-84,-23,-31,-35,54,115,102,68,-76,-112,-107,-58,92,22,104,93,-34,-119,-24,-33,-42}, 148))
                        .matcher(raw);
                while (mj.find()) {
                    try {
                        classifyPrefKey(f, mj.group(1), com.pp.gossiphub.Guard.d(new byte[]{-25,-33,-92,-124}, 141), Double.parseDouble(mj.group(2)), bestVals);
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{121,5,-26,-36,-79,-34}, 86) + pid + com.pp.gossiphub.Guard.d(new byte[]{-22,-119,102,79}, 197), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{13,45,-10}, 76) + hitCount + "|" + ms + "|" + fuel + "|" + coins + "|" + boost + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void handleScan(String valStr, String mode, String kind) {
        stopFreeze();
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{56,-32}, 125) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-23,-127,116,6,43,11,-9,-126,-77,-107,-111,112,84,50,28}, 201));
            return;
        }
        final String sk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{7,47,-59,-51,-7,-124}, 66) : kind.trim().toUpperCase();
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-23,-73,-93,103,94,38,10,-20,-64,-29,-116,116,77,93,59,15}, 172));
            return;
        }
        if (Math.abs(dTarget) < 0.0001) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{101,67,27,19,-24,-34,-88,-39,118,88,56,88,-18,-42,-96,-98,48,89,47,1,-7,-50,-22,-63,54,26,102,84,-83,-125,-92,-114,114,63,109,62,29,-11}, 32));
            return;
        }

        final boolean isXlua = com.pp.gossiphub.Guard.d(new byte[]{117,0,62,-53}, 45).equals(mode);
        final boolean scanInt = com.pp.gossiphub.Guard.d(new byte[]{-38,-17,-115,-73}, 155).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{-26,-128,-71}, 175).equals(mode);
        final boolean scanDbl = isXlua || com.pp.gossiphub.Guard.d(new byte[]{-29,-108,-76,-80}, 162).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{107,12,33}, 47).equals(mode);
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;
        final long dTargetBits = Double.doubleToRawLongBits(dTarget);

        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            final List<long[]> ranges = readWritableRanges(pid, isXlua || com.pp.gossiphub.Guard.d(new byte[]{116,13,34}, 48).equals(mode));
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{24,0,-43,-43,-7,-118,114,87,49,21,-15,-34,-76,-48,104,79,32,9,-85,-57,-84,-123,104,84,60,68,-85,-43,-96,-119,-117,62,8,47,91,-13,-41,-8,-112,119,88,49,90}, 93));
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{82,-20,-55,-75,-102,55}, 125) + pid + com.pp.gossiphub.Guard.d(new byte[]{-102,-71,-106,127}, 181), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-120,-89}, 134).equals(sk)) {
                goldAddrs = outAddrs; goldTypes = outTypes; goldCount = total;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{38,-59,-46}, 97).equals(sk)) {
                gemAddrs = outAddrs; gemTypes = outTypes; gemCount = total;
            } else {
                hitAddrs = outAddrs; hitTypes = outTypes; hitCount = total;
            }

            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{104,37}, 58) + total + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-64,-40}, 133) + t.getMessage());
        }
    }

    private static void handleRefine(String valStr, String kind) {
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{36,-4}, 97) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-104,-66,-123,53,90,60,6,-79,-62,-70,-128,99,69,37,13}, 184));
            return;
        }
        String rk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{60,-42,-14,-124,-78,77}, 121) : kind.trim().toUpperCase();
        long[] rAddrs = com.pp.gossiphub.Guard.d(new byte[]{4,45,-51,-28}, 67).equals(rk) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{-56,-21,-128}, 143).equals(rk) ? gemAddrs : hitAddrs);
        byte[] rTypes = com.pp.gossiphub.Guard.d(new byte[]{34,-53,-17,-122}, 101).equals(rk) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-99}, 146).equals(rk) ? gemTypes : hitTypes);
        int rCnt = com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-13,-102}, 129).equals(rk) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{33,-64,-23}, 102).equals(rk) ? gemCount : hitCount);
        if (rCnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{123,33,40,-6,-54,-7,8,-120,-94,-40,84,-64,-47,-80,-98,47,72,36,30,-8,-34}, 62));
            return;
        }
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-24,-80,-94,100,95,41,11,-17,-63,-28,-115,119,76,34,58,12}, 173));
            return;
        }
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;

        long t0 = System.currentTimeMillis();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{28,34,3,-1,-52,-31}, 51) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-99,-68,-107,98}, 178), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-51,-26,-124,-93}, 138).equals(rk)) goldCount = keep;
            else if (com.pp.gossiphub.Guard.d(new byte[]{82,113,30}, 21).equals(rk)) gemCount = keep;
            else hitCount = keep;
            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{56,-11}, 106) + keep + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{81,79}, 20) + t.getMessage());
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
    }

    private static void handleSetLevel(String valStr) {
        long lvTarget;
        try {
            lvTarget = Math.round(Double.parseDouble(valStr.trim()));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-7,-89,-77,119,78,54,26,-4,-48,-13,-98,116,70,42,2,-83,-62,-66,-121,107,77,53}, 188));
            return;
        }
        int maxCap = getGameMaxLevel();
        if (lvTarget < 1L) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{94,70,21,29,-31,-45,-71,-44,126,71,34,4,-81,-52,-88,-52,106,94,105,4,-30,-57,-74,-112,35,19}, 27));
            return;
        }
        if (lvTarget > (long) maxCap) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{51,-37,-21,-103,-73,69,122,25,39,-22}, 127) + lvTarget + "|" + maxCap + "|" + cachedCurLevel);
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{-64,-40,-116,-110,100,78,31,57,28,-15,-34,-6,-118,108,86,49,16,-76,-64,-79,-125,117,74,32,77,-86,-117,-66,-120,120,7,-92,-1,37,-125,-125,-108,116,112,30,14,5,-11,-39,-7,-71,123,90}, 133));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-101,-96,105}, 215) + Math.max(wrote, (prefOk || prefExtra > 0) ? 1 : 0) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!isGossipMode()) {
            int prefWrote = writePrefTargetsSafe(prefLevelTargets, (double) lvTarget);
            int memWrote = 0;
            if (ensureAttached() && levelCount > 0) {
                memWrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{92,68,20,25,-8,-60,-65,-105,101,85,111,95,-83,-64,-82,-100,108,68,103,7,-26,-48,-86,-115,111,0,86,48,93,-5,-38,-73,-100,56,17,118,1,-11,-61,-14,19,-118,-114,110,44,-7,-33,-91,-55,91,94,40,6,-92,-30,-82,-115}, 25));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{56,-59,-50}, 116) + Math.max(memWrote, prefWrote) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{107,49,43,-28,-39,-70,-127,119,6,13,5,-15,-64,-82,-110,-33,119,78,124,21,-11,-51,-8,-123,99,91,58,26,-4,-42}, 46));
            return;
        }
        if (levelCount <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{110,54,44,-26,-45,-93,-105,36,100,45,18,-13,-10,-50,-3,-76,122,72,59,23,-27,-106,-73,-101,114,64,53,80,-23,-57,-65,-97,127,10,111,72,-13,-57,-75,-60,-31,-72,-32,64,62,-21,-55,-77,-37,73,64,54,20,-74,-12,-72,-97}, 43));
            return;
        }
        int wrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
        if (expCount > 0) {
            writeAddrArray(0.0, expAddrs, expTypes, expCount);
        }
        cachedCurLevel = (int) lvTarget;
        emit(com.pp.gossiphub.Guard.d(new byte[]{-7,-126,-113}, 181) + wrote + "|" + lvTarget + "|" + maxCap);
    }

    private static void handleBoostAll(String enStr, String goldStr, String gemStr) {
        if (!ensureAttached() && prefGoldTargets.isEmpty() && prefEnTargets.isEmpty() && prefGemTargets.isEmpty()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-106,-114}, 211) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-94,-56,-77,-1,-112,114,72,123,8,-20,-42,-71,-97,123,83}, 130));
            return;
        }
        int okParts = 0;
        if (!isRocketHit()) {
            okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{88,114,30,40,-34,-31}, 29), enStr);
        }
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-55,-30,-128,-81}, 142), goldStr);
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{63,-46,-5}, 120), gemStr);
        if (okParts <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{105,55,58,-27,-55,-66,-58,52,4,34,1,-11,-55,-48,-80,-35,117,85,122,30,-7,-38,-77,-43,50,19,38,16,-32,-113,44,119,-83,11,11,28,-4,-56,-26,-74,125,77,33,65,-63,-13,-46}, 44));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{-48,-16,-84}, 146) + okParts + "|" + enStr + "|" + goldStr + "|" + gemStr);
    }

    private static int tryQuickApply(String kind, String valStr) {
        try {
            double dVal = Double.parseDouble(valStr.trim());
            if (isRocketHit()) {
                long iv = Math.max(0L, Math.min(com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27).equals(kind) ? 99999999L : 9999L, Math.round(dVal)));
                dVal = iv;
                int wrote = 0;
                int cnt = com.pp.gossiphub.Guard.d(new byte[]{-124,-83,77,100}, 195).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-99}, 146).equals(kind) ? gemCount : levelCount);
                if (targetPid > 0 && cnt > 0) wrote = writeHitsForKind(dVal, kind);
                boolean pOk = com.pp.gossiphub.Guard.d(new byte[]{20,61,-35,-12}, 83).equals(kind) && writeRocketHitPrefsSafe((int) iv, -1);
                int xOk = writePrefTargetsSafe(com.pp.gossiphub.Guard.d(new byte[]{-117,-92,70,109}, 204).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{117,20,61}, 50).equals(kind) ? prefGemTargets : prefLevelTargets), dVal);
                return (wrote > 0 || pOk || xOk > 0) ? 1 : 0;
            }
            if (!isGossipMode()) {
                List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{124,21,53,-36}, 59).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{23,42,-61}, 80).equals(kind) ? prefGemTargets : prefEnTargets);
                int pw = writePrefTargetsSafe(pts, dVal);
                int mw = (targetPid > 0) ? writeHitsForKind(dVal, kind) : 0;
                return (pw > 0 || mw > 0) ? 1 : 0;
            }
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{-64,-23,-119,-96}, 135).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{121,24,49}, 62).equals(kind) ? gemCount : hitCount);
            if (cnt <= 0) return 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{-58,-17,-13,-102}, 129).equals(kind) || com.pp.gossiphub.Guard.d(new byte[]{-34,-3,-102}, 153).equals(kind)) refreshCachedNumTStr(Math.round(dVal));
            return writeHitsForKind(dVal, kind) > 0 ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void handleSet(String valStr, boolean force, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{-31,-115,-89,83,103,102}, 164) : kind.trim().toUpperCase();
        if (com.pp.gossiphub.Guard.d(new byte[]{6,44,-34,-30,-118}, 74).equals(k)) {
            handleSetLevel(valStr);
            return;
        }
        double dVal;
        try {
            dVal = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{43,-15,-27,-91,-100,104,68,46,2,-91,-54,-74,-113,99,69,77}, 110));
            return;
        }

        if (isRocketHit()) {
            long iv = Math.round(dVal);
            if (com.pp.gossiphub.Guard.d(new byte[]{-125,-84,78,101}, 196).equals(k)) {
                iv = Math.max(0L, Math.min(99999999L, iv));
                dVal = iv;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-15,-112,-71}, 182).equals(k)) {
                iv = Math.max(1L, Math.min(9999L, iv));
                dVal = iv;
            } else {
                handleSetLevel(valStr);
                return;
            }
            boolean hasProc = ensureAttached();
            int wrote = 0;
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{95,114,27}, 24).equals(k) ? gemCount : hitCount);
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{81,123,24,56,-60,-23,-128,-74,84,74}, 31) + cnt);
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{-58,-34,-114,-112,-102,112,29,14,20,-7,-46,-67,-125,54,125,61,7,-78,-105,-16,-101,111,93,108,-119,16,8,-24,-90,115,81,43,67,-47,-40,-82,-68,-34,92,80,55}, 131));
                return;
            }
            emit(com.pp.gossiphub.Guard.d(new byte[]{-110,-104}, 197) + Math.max(wrote, (prefOk || extraPrefOk > 0) ? 1 : 0) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!isGossipMode()) {
            List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133).equals(k) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{31,50,-37}, 88).equals(k) ? prefGemTargets : prefEnTargets);
            int prefWrote = writePrefTargetsSafe(pts, dVal);
            boolean hasProc = ensureAttached();
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{86,127,3,42}, 17).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-59,-28,-115}, 130).equals(k) ? gemCount : hitCount);
            int memWrote = 0;
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{96,8,41,-49,-11,-102,-79,73,101,57}, 46) + cnt);
                    return;
                }
                memWrote = writeHitsForKind(dVal, k);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-113,-107,88,75,39,28,-92,-110,-30,-116,111,105,91,125,21,-11,-102}, 202) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{62,27,124,15,-5,-55,-8,21,-116,-108,116,50,-25,-59,-65,-49,93,84,34,8,-86,-24,-92,-117}, 30));
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-11,-98,-68,75}, 178).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-23,-120,-95}, 174).equals(k) && freezeGemOn) freezeGemVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{44,-58,-30,-108,-94,93}, 105).equals(k) && freezeEnOn) freezeEnVal = dVal;
            emit(com.pp.gossiphub.Guard.d(new byte[]{122,48}, 45) + Math.max(memWrote, prefWrote) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-30,-70,-94,107,80,49,8,-16,-65,-10,-68,-114,121,85,43,88,-2,-59,-11,-102,124,70,113,2,-6,-64,-93,-123,101,77}, 167));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-61,-20,-114,-91}, 132).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{88,123,16}, 31).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{12,20,-45,-57,-75,-60,66,87,53,15,95,-51,-60,-78,-104,58,120,52,27,-74,-45,-67,-127,97,69}, 73));
            return;
        }
        if (cnt > 150 && !force) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-106,-78,83,113,11,32,-53,-1,-109,-109}, 216) + cnt);
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{31,56,-38,-15}, 88).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{-10,-107,-94}, 177).equals(k)) {
            refreshCachedNumTStr(Math.round(dVal));
        }
        int wrote = writeHitsForKind(dVal, k);
        if (com.pp.gossiphub.Guard.d(new byte[]{-61,-20,-114,-91}, 132).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{14,45,-54}, 73).equals(k) && freezeGemOn) freezeGemVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-5,-111,-95,85,104}, 150).equals(k) && freezeEnOn) freezeEnVal = dVal;
        emit(com.pp.gossiphub.Guard.d(new byte[]{-105,-93}, 192) + wrote + "|" + formatNum(dVal) + "|" + k);
    }

    private static void handleFreeze(String valStr, boolean on, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{-110,-72,80,102,20,43}, 215) : kind.trim().toUpperCase();
        if (!on) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-118,-95}, 136).equals(k)) freezeGoldOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-77,88}, 215).equals(k)) freezeGemOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{20,35,-41,-14,-122}, 71).equals(k)) serveLockOn = false;
            else freezeEnOn = false;
            if (!freezeEnOn && !freezeGoldOn && !freezeGemOn && !serveLockOn) stopFreeze();
            emit(com.pp.gossiphub.Guard.d(new byte[]{41,-14,-99,-80,-37,118}, 111) + k);
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-30,-70}, 167) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-74,-36,-89,-45,124,94,36,79,-4,-40,-94,-123,99,71,47}, 150));
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{-7,-116,-70,81,99}, 170).equals(k)) {
            if (!isGossipMode()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-44,-52,-100,-117,127,90,46,74,-54,-57,-82,-120,37,72,44,1,-22,-128,-42,-83,-35,115,85,54,0,-72,-47,-71,-121,52,116,61,2,-29,-58,-66,-51,68,74,56,11,-25,-43}, 145));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{97,58,84,-8}, 39) + sv + com.pp.gossiphub.Guard.d(new byte[]{36,36,-45,-25,-126,-74,110}, 88) + (res != null ? res[0] : 0) + "|" + (res != null ? res[2] : 0));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-124,-83,77,100}, 195).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-14}, 129).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{109,59,50,-28,-44,-29,0,-101,-127,31,31,8,-24,-44,-6,-86,97,89,53,85,-43,-33,-66,-47,118,70,60,30,-8}, 40));
            return;
        }
        if (cnt > 250) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{13,39,-60,-28,-32,-115,-92,82,120,38}, 67) + cnt);
            return;
        }
        double fv;
        try { fv = Double.parseDouble(valStr.trim()); } catch (Throwable t) { fv = 999.0; }
        if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{127,24,58,-47}, 56).equals(k)) fv = Math.max(0.0, Math.min(99999999.0, Math.round(fv)));
            else fv = Math.max(1.0, Math.min(9999.0, Math.round(fv)));
        }
        if (!isScannerGame() && (com.pp.gossiphub.Guard.d(new byte[]{-125,-84,78,101}, 196).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{125,28,53}, 58).equals(k))) {
            refreshCachedNumTStr(Math.round(fv));
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{-122,-81,-77,90}, 193).equals(k)) {
            freezeGoldVal = fv;
            freezeGoldOn = true;
        } else if (com.pp.gossiphub.Guard.d(new byte[]{94,125,26}, 25).equals(k)) {
            freezeGemVal = fv;
            freezeGemOn = true;
        } else {
            freezeEnVal = fv;
            freezeEnOn = true;
        }
        writeHitsForKind(fv, k);
        startFreezeThreadIfNeeded();
        emit(com.pp.gossiphub.Guard.d(new byte[]{115,40,66,-18}, 53) + formatNum(fv) + "|" + k);
    }

    private static void startFreezeThreadIfNeeded() {
        if (freezeThread == null || !freezeThread.isAlive()) {
            freezeThread = new Thread(() -> {
                Thread.currentThread().setPriority(Thread.MIN_PRIORITY);
                while (freezeEnOn || freezeGoldOn || freezeGemOn || serveLockOn) {
                    try {
                        if (targetPid <= 0 || !new File(com.pp.gossiphub.Guard.d(new byte[]{-88,-42,-73,-117,96,13}, 135) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{24,59,16,-7}, 55)).exists()) {
                            freezeEnOn = false; freezeGoldOn = false; freezeGemOn = false; serveLockOn = false;
                            break;
                        }
                        if (freezeEnOn) writeHitsForKind(freezeEnVal, com.pp.gossiphub.Guard.d(new byte[]{-4,-106,-78,68,114,13}, 185));
                        if (freezeGoldOn) writeHitsForKind(freezeGoldVal, com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27));
                        if (freezeGemOn) writeHitsForKind(freezeGemVal, com.pp.gossiphub.Guard.d(new byte[]{-19,-116,-91}, 170));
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
                    shProc = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{56,2}, 75) });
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{47,11,-12,-42,-74,-63,116,126,78,125}, 70) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{95,110,31,50,-45}, 30)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{37,5,-6,-36,-68,-57,114,68,52,67}, 76) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{29,40,-39,-16,-111}, 92)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{-58,-96,-99,121,95,106,26,-1,-50,-74,-128,36}, 175) + fx + " " + fy + " " + fx + " " + fy + com.pp.gossiphub.Guard.d(new byte[]{105,94,-78,-106,-49}, 73);
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{15,62,-49,-30,-125}, 78)));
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
                            String c = com.pp.gossiphub.Guard.d(new byte[]{85,53,10,-20,-52,-9,-126,116,68,115}, 60) + tapX + " " + tapY + "\n";
                            os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-14,-127,-78,89,102}, 179)));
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{98,22,29,-79,-29}, 35) + tapX + "|" + tapY);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{25,-31,-34,-72,-104,43,94,40,24,-89}, 112) + sx + " " + sy + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-64,-13,-4,-105,-76}, 129)));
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
                        if (b.code.equals(com.pp.gossiphub.Guard.d(new byte[]{-5,-108}, 152) + a.code)) {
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
                        String prevCode = pfx + String.format(java.util.Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-66,-118,-21,-100}, 155), lv - 1);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{-44,-78,-117,111,77,120,3,-9,-59,-12}, 189) + tx + " " + ty + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{105,20,37,-52,-19}, 40)));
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
        String cmd = com.pp.gossiphub.Guard.d(new byte[]{-82,-120,117,81,55,66,-14,-41,-42,-82,-104,60}, 199) + x1 + " " + y1 + " " + x2 + " " + y2 + com.pp.gossiphub.Guard.d(new byte[]{-82,-100,-11,-37,0}, 142);
        os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{114,1,50,-39,-26}, 51)));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{53,73,42,24,-11,-102}, 26) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{108,15,-28,-51}, 67), "r");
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{114,12,-23,-43,-70,-41}, 93) + pid + com.pp.gossiphub.Guard.d(new byte[]{-101,-66,-105,124}, 180), "r");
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

        final byte[] bMapItems = com.pp.gossiphub.Guard.d(new byte[]{-23,-4,-81,-128,112,86,74,56,17,-24}, 132).getBytes(com.pp.gossiphub.Guard.d(new byte[]{111,30,47,-62,-29}, 46));
        final byte[] bItems = com.pp.gossiphub.Guard.d(new byte[]{-87,-68,107,85,37,50,13}, 196).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-13,-126,-77,70,103}, 178));
        final byte[] bEmpty = com.pp.gossiphub.Guard.d(new byte[]{-42,-123,-100,117,71,34,12,-41,-36,-89,-97,100}, 187).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-25,-106,-89,74,107}, 166));
        final byte[] bCode = com.pp.gossiphub.Guard.d(new byte[]{-59,-104,-123,106,64,38}, 168).getBytes(com.pp.gossiphub.Guard.d(new byte[]{95,110,31,50,-45}, 30));
        final byte[] bPos = com.pp.gossiphub.Guard.d(new byte[]{56,43,-29,-35,-94,-103,123,71,34,2}, 85).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-126,-79,66,105,118}, 195));
        final byte[] bX = com.pp.gossiphub.Guard.d(new byte[]{116,103,47}, 25).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-19,-104,-87,64,97}, 172));
        final byte[] bY = com.pp.gossiphub.Guard.d(new byte[]{81,4,3}, 60).getBytes(com.pp.gossiphub.Guard.d(new byte[]{34,-47,-30,-119,-106}, 99));
        final byte[] bComp = com.pp.gossiphub.Guard.d(new byte[]{-60,-105,-124,105,72,52,12,-20,-60,-82,-85,-115}, 169).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-56,-5,-124,-81,76}, 137));
        final byte[] bOrders = com.pp.gossiphub.Guard.d(new byte[]{-27,-8,-87,-105,96,70,48,18}, 136).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-7,-124,-75,92,125}, 184));
        final byte[] bSlotCount = com.pp.gossiphub.Guard.d(new byte[]{27,-54,-57,-65,-99,101,115,32,27,-29,-40}, 118).getBytes(com.pp.gossiphub.Guard.d(new byte[]{102,21,38,-51,-22}, 39));
        final byte[] bReqs = com.pp.gossiphub.Guard.d(new byte[]{-47,-124,-120,124,73,34,31,-25,-47,-66,-105,127,68,60}, 188).getBytes(com.pp.gossiphub.Guard.d(new byte[]{3,50,-61,-42,-9}, 66));
        final byte[] bState = com.pp.gossiphub.Guard.d(new byte[]{-81,-66,115,107,95,41,25}, 194).getBytes(com.pp.gossiphub.Guard.d(new byte[]{92,111,24,51,-48}, 29));
        final byte[] bWP = com.pp.gossiphub.Guard.d(new byte[]{19,-62,-33,-76,-98,124,111,50,31,-14,-36,-89,-94,112,89,61,29}, 126).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-31,-20,-99,-76,85}, 160));
        final byte[] bCodeKey = com.pp.gossiphub.Guard.d(new byte[]{93,82,56,30}, 30).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-30,-111,-94,73,86}, 163));
        final byte[] bRest = com.pp.gossiphub.Guard.d(new byte[]{72,27,10,-10,-60,-83,-115,-101,110,72,21,15,-12,-38,-78,-124}, 37).getBytes(com.pp.gossiphub.Guard.d(new byte[]{35,-46,-29,-10,-105}, 98));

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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{59,67,32,30,-13,-128}, 20) + pid + com.pp.gossiphub.Guard.d(new byte[]{16,51,24,-15}, 63), "r");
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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-75,-55,-86,-104,117,26}, 154) + pid + com.pp.gossiphub.Guard.d(new byte[]{28,63,20,-3}, 51), "r");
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
            byte[] pat = String.valueOf(val).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-35,-24,-103,-80,81}, 156));
            List<long[]> ranges = readWritableRanges(targetPid, true);
            RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{70,-8,-43,-87,-122,43}, 105) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-24,-117,96,73}, 199), "r");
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
        return writeHitsForKind(dVal, com.pp.gossiphub.Guard.d(new byte[]{-50,-28,-116,-70,64,127}, 139));
    }

    private static int writeHitsForKind(double dVal, String kind) {
        long[] addrs = com.pp.gossiphub.Guard.d(new byte[]{49,-38,-8,-105}, 118).equals(kind) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{-17,-126,-85}, 168).equals(kind) ? gemAddrs : (com.pp.gossiphub.Guard.d(new byte[]{7,47,-33,-19,-117}, 75).equals(kind) ? levelAddrs : hitAddrs));
        byte[] types = com.pp.gossiphub.Guard.d(new byte[]{21,62,-36,-21}, 82).equals(kind) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{83,118,31}, 20).equals(kind) ? gemTypes : (com.pp.gossiphub.Guard.d(new byte[]{1,41,-35,-17,-123}, 77).equals(kind) ? levelTypes : hitTypes));
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{108,15,36}, 43).equals(kind) ? gemCount : (com.pp.gossiphub.Guard.d(new byte[]{-15,-103,-83,95,117}, 189).equals(kind) ? levelCount : hitCount));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{71,-9,-44,-86,-121,44}, 104) + pid + com.pp.gossiphub.Guard.d(new byte[]{-97,-94,-117,96}, 176), com.pp.gossiphub.Guard.d(new byte[]{67,39}, 49));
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
        return com.pp.gossiphub.Guard.d(new byte[]{87,60}, 56);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-10,-82,-94,117,93,56,8,-84,-24,-91,-128,102,7,36,10,-21,-48,-74,-63,105,108,30,50,18,-9,-61,-7,-98,120,68,117,51,-4,-63,-94,-103,127,14,5,13,-7,-56,-90,-102}, 179));
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-119,-105}, 204) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-75,-35,-96,-46,127,95,59,78,-1,-39,-91,-124,96,70,32}, 149));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{34,-6,-22,-76,-122,108,1,7,48,13,-18,-43,-85,-38,81,89,37,20,-6,-58,-13,-112,126,81,61,10,-83,-54,-94,-104,122,92,107,70,-15,-52,-90,-116,33,84,94,46,93,-35,-53,-86,-107,97,23,5,16,-26,-59,-73}, 103));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-90,69,119,14,63,-60,-46}, 182) + res[0] + "|" + res[1] + "|" + res[2] + "|" + targetCoins);
    }

    private static List<long[]> readServeLuaRanges(int pid) throws Exception {
        List<long[]> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{93,-31,-62,-96,-115,34}, 114) + pid + com.pp.gossiphub.Guard.d(new byte[]{51,86,59,9,-21}, 28)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{-117,-72,-98,37,87,102}, 171))) continue;
                if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{-73,-45,-77,-125,59}, 152)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{103,20,-1,-42,-80,-122,111,14}, 72)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-102,110,68,45,7,-11,-119}, 205))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{20,-18,-62,-69,-123,96,7}, 112)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-43,-93,-103}, 149)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{81,-15,-39,-71,-125}, 127))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-20,-128,114,107}, 194)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-106,117,70}, 195)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-53,-70,-128,106,67,40}, 170))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{48,29,-22,-44}, 91)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-36,-90,-116,96,67,37,5,-22,-64,-75,-119,104,65}, 176)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{99,36,2,-12,-41,-72}, 56))) {
                    continue;
                }
                int sp = line.indexOf(' ');
                int dash = line.indexOf('-');
                if (dash <= 0 || sp <= dash) continue;
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{56,-16,-119}, 100), 6);
                boolean isBareAnon = (toks.length < 6 || toks[5].trim().length() == 0);
                boolean isLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{22,13,-27,-59,-89,-46,74,67,40,59}, 77))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{48,-21,-57,-89,-119,60,73,45,1,-31,-2,-83,-66,-110,113,83,56,39}, 107))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{76,87,59,27,-3,-120,-94,-109,122,74,34}, 23))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{49,-24,-58,-88,-120,63,78,38,15,-32,-52,-45,-79,-98}, 106))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-34,-80,-107,99,111}, 151));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{29,33,2,-32,-51,-30}, 50) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-109,-74,-97,116}, 188), com.pp.gossiphub.Guard.d(new byte[]{-29,-57}, 145));
            java.nio.channels.FileChannel ch = raf.getChannel();
            byte[] buf = new byte[1048576];
            ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);

            long[] sCodeMap = new long[32]; int nCodeMap = 0;
            long[] sPrice = new long[32]; int nPrice = 0;
            long[] sColl = new long[32]; int nColl = 0;
            long[] sSell = new long[32]; int nSell = 0;
            long gold500Ptr = 0L;

            byte[] bCodeMap = com.pp.gossiphub.Guard.d(new byte[]{49,36,-13,-51,-67,-102,85,90,48,22,-47,-34,-66,-119,103,74,1,10,-6}, 92).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bPrice = com.pp.gossiphub.Guard.d(new byte[]{-61,-64,-72,-109,106}, 147).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bColl = com.pp.gossiphub.Guard.d(new byte[]{43,-24,-54,-87,-127,96,86,19,5,8,-1,-49,-72,-120}, 104).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bGold500 = com.pp.gossiphub.Guard.d(new byte[]{-47,-70,-104,119,31,100,64,-65}, 182).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell1 = com.pp.gossiphub.Guard.d(new byte[]{31,14,-26,-59,-95,-119,97,117,54,10,-31,-60}, 76).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell2 = com.pp.gossiphub.Guard.d(new byte[]{-52,-97,-84,-101,113,80,50,20,-2,-24,-91,-97,118,81}, 161).getBytes(java.nio.charset.StandardCharsets.US_ASCII);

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
                                        if (cur != null && cur.startsWith(com.pp.gossiphub.Guard.d(new byte[]{64,41,9,-32,-114}, 39))) {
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
