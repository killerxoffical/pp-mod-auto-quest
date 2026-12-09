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
    private static volatile String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{84,61,2,-29,-58,-66,-123,109,89,40,6,-6}, 51);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-118,-110,74,89,42,24,-19,-120,-92,-114,96,71,40,66,-25,-63,-42,-78,-104,120}, 207));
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
            BufferedReader in = new BufferedReader(new InputStreamReader(inStream, com.pp.gossiphub.Guard.d(new byte[]{-42,-10,-121,-51,-57}, 131)));
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) continue;
                String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{38,-27}, 122), -1);
                String cmd = parts[0];
                if (com.pp.gossiphub.Guard.d(new byte[]{10,47,-48,-20}, 91).equals(cmd)) {
                    stopFreeze();
                    stopAutoTap();
                    break;
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-123,-80,64,116,19,60,-43}, 214).equals(cmd) && parts.length >= 3) {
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
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-122,-78,81,101,0,42}, 199).equals(cmd)) {
                    handleAttach();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-28,-124,-96,81,107,5,37,-50}, 146).equals(cmd)) {
                    handleAutoFind();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{73,127,10,61,-61}, 27).equals(cmd)) {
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
                    emit(com.pp.gossiphub.Guard.d(new byte[]{38,-16,-7,-113,-70,77,115}, 109));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{39,-48,-13,-97}, 116).equals(cmd) && parts.length >= 3) {
                    String skind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109}, 153);
                    handleScan(parts[1], parts[2], skind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-29,-107,-87,71,99,9}, 177).equals(cmd) && parts.length >= 2) {
                    String rkind = parts.length >= 3 ? parts[2] : com.pp.gossiphub.Guard.d(new byte[]{127,23,61,-59,-15,-116}, 58);
                    handleRefine(parts[1], rkind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{115,122,10}, 32).equals(cmd) && parts.length >= 2) {
                    boolean force = parts.length >= 3 && "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-27,-15,-101,-81,91,98}, 160);
                    handleSet(parts[1], force, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-89,85,127,115,27,43,-39,-9}, 195).equals(cmd) && parts.length >= 2) {
                    handleSetLevel(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{93,113,18,47,-49,-27,-104,-76,91}, 31).equals(cmd) && parts.length >= 4) {
                    handleBoostAll(parts[1], parts[2], parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{7,54,-64,-25,-107,-80,76,98,3,56,-34}, 84).equals(cmd) && parts.length >= 2) {
                    handleServeBoost(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{125,8,56,-44,-7,-103,-83,66,98}, 46).equals(cmd) && parts.length >= 2) {
                    try {
                        int ms = Integer.parseInt(parts[1].trim());
                        tapMs = Math.max(150, Math.min(1200, ms));
                        emit(com.pp.gossiphub.Guard.d(new byte[]{-36,-2,-119,-112}, 143) + tapMs);
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{39,-46,-38,-5,-121,-71}, 97).equals(cmd) && parts.length >= 3) {
                    boolean on = "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{88,114,30,40,-34,-31}, 29);
                    handleFreeze(parts[1], on, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{69,123,3,39,-63}, 21).equals(cmd) && parts.length >= 5) {
                    try {
                        popL = Integer.parseInt(parts[1].trim());
                        popT = Integer.parseInt(parts[2].trim());
                        popR = Integer.parseInt(parts[3].trim());
                        popB = Integer.parseInt(parts[4].trim());
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-113,-72,88,100,30,40,-40}, 206).equals(cmd) && parts.length >= 6) {
                    handleAutoTap(parts[1], parts[2], parts[3], parts[4], parts[5]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-33,-24,-120,-76,78,120,8}, 158).equals(cmd) && parts.length >= 4) {
                    handleAutoTap(parts[1], parts[2], com.pp.gossiphub.Guard.d(new byte[]{25,15,110}, 32), com.pp.gossiphub.Guard.d(new byte[]{118,80,-75,-108}, 71), parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-106,-80,76,114,30,33,42,-54,-14,-120,-70,74}, 197).equals(cmd)) {
                    stopAutoTap();
                    emit(com.pp.gossiphub.Guard.d(new byte[]{93,111,38,73}, 28));
                } else {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{54,-18,-28,-66,-124,96,66,59,5,-86,-54,-89,-118,107,68,42,7}, 115));
                }
            }
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-118,-110}, 207) + t.getMessage());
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
            return new String(b, 0, end, com.pp.gossiphub.Guard.d(new byte[]{115,17,34,-82,-102}, 38)).trim();
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    private static boolean isRocketHit() {
        return com.pp.gossiphub.Guard.d(new byte[]{54,12,-31,-54,-91,-85,-106,116,72}, 68).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{10,-25,-54,-24,-105,107,64,41,4,-12,-79,-42,-76,-120}, 105).equals(activeGamePkg);
    }

    private static boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{32,10,-32,-49,-52,-67,-113,105,82,41,28,-22}, 67).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-13,-64,-93,-61,94,74,51,46,-23,-54,-81,-117,99,13,1,9,-31,-16,-51,-98,-114,110,83,42,29,-27}, 144).equals(activeGamePkg);
    }

    private static boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{41,27,-15,-41,-78,-118,105,74,44,4,-14}, 74).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{30,-13,-42,-12,-108,97,68,34,16,-26,-54,-90,-112,119,1,45,31,-11,-37,-66,-122,101,78,40,0,-10}, 125).equals(activeGamePkg);
    }

    private static boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{94,36,2,-31,-53,-92}, 46).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-118,40,85,45,13,-84,-53,-95,-78}, 169).equals(activeGamePkg);
    }

    private static boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-95,-106,98,69,46,14,27,-15,-54,-78}, 197).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{82,63,2,-96,-54,-83,-122,111,7,44,21,-25,-62,-85,-115,102,78,55,49}, 49).equals(activeGamePkg);
    }

    private static boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-71,-116,122,78,34,6,-28,-61}, 206).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-93,-80,-109,51,93,53,30,-73,-39,-82,-101,59,67,63,1}, 192).equals(activeGamePkg);
    }

    private static boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{95,41,27,-29,-63,-74,-97,120}, 60).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{24,-11,-44,-10,-112,119,88,49,93,-15,-61,-79,-107,119,3,45,2,-25}, 123).equals(activeGamePkg);
    }

    private static boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-62,-85,-112,113,72,48,55,31,-17,-34,-76,-120}, 165).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-50,-93,-122,36,68,45,21,-31,-64,-93,-126,111,68,51,113,25,-14,-49,-88,-109,105,80,54,4,-9,-37,-95}, 173).equals(activeGamePkg);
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
        if (isGossipMode()) return 200;
        return 150;
    }

    private static String activeGameLabel() {
        if (isRocketHit()) return com.pp.gossiphub.Guard.d(new byte[]{-33,-61,-88,-127,108,92,103,46,-20,-48}, 141);
        if (isCcMode()) return com.pp.gossiphub.Guard.d(new byte[]{36,-18,-60,-85,-112,34,98,50,42,23,-18,-39,-87}, 103);
        if (isCmtMode()) return com.pp.gossiphub.Guard.d(new byte[]{103,49,27,-15,-44,-48,-2,-80,117,85,63,11,-72,-29,-81,-106,123,92,60}, 36);
        if (isPinJamMode()) return com.pp.gossiphub.Guard.d(new byte[]{-102,-128,102,7,12,4,-23}, 202);
        if (isDragonDownMode()) return com.pp.gossiphub.Guard.d(new byte[]{5,18,30,-7,-46,-78,-37,94,86,47,25}, 65);
        if (isWaveholdMode()) return com.pp.gossiphub.Guard.d(new byte[]{4,19,-25,-43,-89,-127,97,72,113,38,-24,-37,-77,-58,86,80,34,12,-27}, 83);
        if (isCrazyAimMode()) return com.pp.gossiphub.Guard.d(new byte[]{-57,-47,-93,-101,121,63,127,52,17}, 132);
        if (isGossipMode()) return com.pp.gossiphub.Guard.d(new byte[]{125,54,11,-28,-33,-91,-44,91,83,35,18,-32,-36}, 58);
        return activeGameId.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-10,-79,-126,107}, 177) : activeGameId;
    }

    private static boolean findTargetProcess() {
        File procDir = new File(com.pp.gossiphub.Guard.d(new byte[]{94,-32,-35,-95,-114}, 113));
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
            File cmdFile = new File(e, com.pp.gossiphub.Guard.d(new byte[]{67,82,58,17,-11,-43,-65}, 32));
            if (!cmdFile.exists()) continue;
            String cmd = readCmdline(cmdFile);
            if (singleProc) {
                if (activeGamePkg.equals(cmd)
                        || (isRocketHit() && com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-128,126,83,36,11,-7,-126,-93,-125,125}, 118).equals(cmd))
                        || (isCcMode() && com.pp.gossiphub.Guard.d(new byte[]{127,84,55,87,-54,-42,-81,-78,117,94,59,31,-9,-127,-115,-123,109,68,57,42,-6,-46,-81,-106,97,81}, 28).equals(cmd))
                        || (isCmtMode() && com.pp.gossiphub.Guard.d(new byte[]{-34,-77,-106,52,84,33,4,-30,-48,-90,-118,102,80,55,65,-19,-33,-75,-101,126,70,37,14,-24,-64,-74}, 189).equals(cmd))
                        || (isPinJamMode() && com.pp.gossiphub.Guard.d(new byte[]{-28,-55,-88,-54,115,75,47,78,21,-1,-48}, 135).equals(cmd))
                        || (isDragonDownMode() && com.pp.gossiphub.Guard.d(new byte[]{18,-1,-62,-32,-118,109,70,47,71,-20,-43,-89,-126,107,77,38,14,-9,-15}, 113).equals(cmd))
                        || (isWaveholdMode() && com.pp.gossiphub.Guard.d(new byte[]{-38,-73,-102,56,84,58,23,-68,-48,-87,-126,32,90,32,24}, 185).equals(cmd))
                        || (isCrazyAimMode() && com.pp.gossiphub.Guard.d(new byte[]{18,-1,-62,-32,-118,109,70,47,71,-21,-43,-89,-97,125,13,35,8,-19}, 113).equals(cmd))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                }
            } else {
                if (com.pp.gossiphub.Guard.d(new byte[]{32,13,-20,-114,-46,-69,-113,123,94,61,24,-11,-46,-91,-37,115,92,33,2,-7,-33,-90,-116,126,73,37,27,-78,-32,-89,-120,97}, 67).equals(cmd)
                        || (cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{-42,-65,-100,125,68,60,3,-21,-37,-86,-120,116}, 177)) && cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{14,20,19,-4,-43}, 52)))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-113,47,77,90,44,26,-7,-36,-69,-108,125,68,120,18,-5,-64,-95,-104,96,71,47,31,-18,-60,-72}, 164).equals(cmd) || cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{-12,-35,-94,-125,102,94,37,13,-7,-56,-90,-102}, 147))) {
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{-51,-37}, 136) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-95,-55,-52,-2,-109,115,79,122,11,-19,-39,-72,-100,122,84}, 129));
                return;
            }
            if (singleProc || targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{26,120,63,16,-7}, 32)) || attempt == 4) {
                break;
            }
            try { Thread.sleep(350); } catch (InterruptedException ignored) { break; }
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{53,-8}, 101) + targetPid + "|" + targetProcName);
    }

    private static boolean ensureAttached() {
        if (isScannerGame()) {
            if (targetPid > 0 && new File(com.pp.gossiphub.Guard.d(new byte[]{-5,-125,96,94,51,64}, 212) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{73,-24,-59,-77,-111}, 102)).exists()) {
                return true;
            }
        } else if (targetPid > 0 && targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{65,-35,-40,-75,-110}, 123)) && new File(com.pp.gossiphub.Guard.d(new byte[]{71,-9,-44,-86,-121,44}, 104) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{72,-21,-60,-76,-112}, 103)).exists()) {
            return true;
        }
        int prevPid = targetPid;
        boolean ok = findTargetProcess();
        if (ok && targetPid != prevPid) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-107,-104}, 197) + targetPid + "|" + targetProcName);
        }
        return ok;
    }

    private static List<long[]> readWritableRanges(int pid, boolean strictHeapOnly) throws Exception {
        List<long[]> out = new ArrayList<>();
        List<long[]> anonFallback = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{112,14,-17,-45,-72,-43}, 95) + pid + com.pp.gossiphub.Guard.d(new byte[]{-89,-54,-89,-107,119}, 136)));
        String line;
        while ((line = br.readLine()) != null) {
            if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{-66,-49,-85,-42,106,25}, 158))) continue;
            if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{-71,-47,-79,-123,61}, 150)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-126,-65,-110,121,93,45,10,-87}, 173)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{121,3,-15,-35,-74,-98,98,0}, 86))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{28,-10,-38,-93,-99,120,31}, 120)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{72,-28,-44,-88}, 102)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-115,101,69,71}, 195))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{13,35,19,-12}, 35)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-74,-61,-94,-109}, 152)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{85,32,26,-4,-43,-94}, 52))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{58,23,-4,-62}, 81)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-56,-86,-128,108,79,81,49,30,-12,-55,-75,-108,125}, 164)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{19,20,-14,-60,-89,-120}, 72))) {
                continue;
            }
            boolean isNamedLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-124,106,76,44,91,-20,-10,-36,-66,-93,118,91,53,20,-8,-43,-120}, 198))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{100,63,19,-13,-43,-32,-76,125,90,9}, 63))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{41,-16,-34,-96,-128,55,95,40,31,-19,-57}, 114))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{20,15,-29,-61,-91,-48,99,77,42,7,-23,-56,-84,-127}, 79));
            if (!isNamedLuaHeap) {
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{25,23,-88}, 69), 6);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{45,-5,-31,-86,-105,112,75,49,64,55,-1,-49,-66,-108,104,25,49,4,-74,-37,-69,-121,50,67,37,1,-32,-60,-94,-116}, 104));
            return;
        }
        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            RandomAccessFile memProbe = null;
            try {
                memProbe = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{98,28,-7,-59,-86,-57}, 77) + pid + com.pp.gossiphub.Guard.d(new byte[]{-127,-96,-119,102}, 174), com.pp.gossiphub.Guard.d(new byte[]{74,32}, 56));
            } catch (Throwable permEx) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-64,-40,-111,-115,110,84,16,8,48,-68,-23,-75,-106,108,23,36,16,-27,-58,-69,-125,117,75,110,69,-8,-34,-72,-121,40,117,41,10,-16,-125,-115,-81,32,118,80,125,42,-42,-102,-118,-99,99,66,60,26,-12,-63,-8}, 133));
                return;
            } finally {
                if (memProbe != null) try { memProbe.close(); } catch (Throwable ignored) {}
            }
            final List<long[]> ranges = readWritableRanges(pid, true);
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-37,-63,-110,-108,58,75,61,22,-14,-44,-74,-97,119,17,61,10,-29,-62,-66,-110,42,80,45,19}, 158));
                return;
            }

            final byte[] bEnergy = com.pp.gossiphub.Guard.d(new byte[]{124,86,50,4,-14,-51}, 25).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-56,-5,-124,-81,76}, 137));
            final byte[] bEnergyVal = com.pp.gossiphub.Guard.d(new byte[]{112,90,54,0,-10,-55,-103,-113,97,89,46}, 21).getBytes(com.pp.gossiphub.Guard.d(new byte[]{93,104,25,48,-47}, 28));
            final byte[] bLastEnergy = com.pp.gossiphub.Guard.d(new byte[]{90,9,25,-11,-64,-90,-76,126,74,60,10,-11}, 55).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-27,-112,-95,72,105}, 164));
            final byte[] bMValue = com.pp.gossiphub.Guard.d(new byte[]{22,-59,-49,-71,-101,99,80}, 123).getBytes(com.pp.gossiphub.Guard.d(new byte[]{57,-60,-11,-100,-67}, 120));
            final byte[] bAnimTo = com.pp.gossiphub.Guard.d(new byte[]{74,25,12,-48,-58,-70,-107,65,113,87,48,29,-17,-45,-74,-106,67,89}, 39).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-42,-27,-106,-67,90}, 151));
            final byte[] bPropType = com.pp.gossiphub.Guard.d(new byte[]{-96,-76,113,77,49,5,13,-22,-60,-120,-126,106,92}, 197).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-4,-113,-72,83,112}, 189));
            final byte[] bGold = com.pp.gossiphub.Guard.d(new byte[]{-77,-100,126,85}, 212).getBytes(com.pp.gossiphub.Guard.d(new byte[]{44,-33,-24,-125,-96}, 109));
            final byte[] bGd = com.pp.gossiphub.Guard.d(new byte[]{19,-9}, 116).getBytes(com.pp.gossiphub.Guard.d(new byte[]{117,0,49,-40,-7}, 52));
            final byte[] bGem = com.pp.gossiphub.Guard.d(new byte[]{30,-3,-38}, 121).getBytes(com.pp.gossiphub.Guard.d(new byte[]{44,-33,-24,-125,-96}, 109));
            final byte[] bFgem = com.pp.gossiphub.Guard.d(new byte[]{56,26,-7,-42}, 94).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-111,-68,77,100,5}, 208));
            final byte[] bGemGive = com.pp.gossiphub.Guard.d(new byte[]{24,-5,-48,-125,-68,115,79,61}, 127).getBytes(com.pp.gossiphub.Guard.d(new byte[]{2,49,-62,-23,-10}, 67));
            final byte[] bGemBuy = com.pp.gossiphub.Guard.d(new byte[]{-93,-122,111,126,2,42,7}, 196).getBytes(com.pp.gossiphub.Guard.d(new byte[]{88,107,20,63,-36}, 25));
            final byte[] bGoldGive = com.pp.gossiphub.Guard.d(new byte[]{-63,-86,-120,103,125,6,9,9,-5}, 166).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-128,-77,-68,87,116}, 193));
            final byte[] bGoldBuy = com.pp.gossiphub.Guard.d(new byte[]{41,2,-32,-49,-107,-85,125,94}, 78).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-3,-120,-71,80,113}, 188));
            final byte[] bValueKey = com.pp.gossiphub.Guard.d(new byte[]{64,52,24,-26,-41}, 54).getBytes(com.pp.gossiphub.Guard.d(new byte[]{121,4,53,-36,-3}, 56));

            final byte[] bLevel = com.pp.gossiphub.Guard.d(new byte[]{0,-18,-36,-84,-124}, 108).getBytes(com.pp.gossiphub.Guard.d(new byte[]{127,14,63,-46,-13}, 62));
            final byte[] bUserLevel = com.pp.gossiphub.Guard.d(new byte[]{24,-1,-50,-72,-91,109,81,35,9}, 109).getBytes(com.pp.gossiphub.Guard.d(new byte[]{24,43,-44,-1,-100}, 89));
            final byte[] bExp = com.pp.gossiphub.Guard.d(new byte[]{60,0,-25}, 89).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-9,-122,-73,90,123}, 182));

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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{55,71,36,26,-9,-100}, 24) + pid + com.pp.gossiphub.Guard.d(new byte[]{58,89,54,31}, 21), "r");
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{17,45,14,-12,-39,-10}, 62) + pid + com.pp.gossiphub.Guard.d(new byte[]{62,93,42,3}, 17), "r");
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{-61,-25,-68,-17,-126}, 130) + ms + com.pp.gossiphub.Guard.d(new byte[]{-78,-35,112,27,54,89,-12,-105,-70,-43,120,18,62}, 206) + getGameMaxLevel());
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
            String coinsStr = (refGold >= 0) ? String.valueOf(refGold) : com.pp.gossiphub.Guard.d(new byte[]{59,24}, 22);
            String gemsStr = (refGem >= 0) ? String.valueOf(refGem) : com.pp.gossiphub.Guard.d(new byte[]{-111,-10}, 188);
            emit(com.pp.gossiphub.Guard.d(new byte[]{-32,-122,-93}, 161) + hitCount + "|" + ms + "|" + enStr + "|" + coinsStr + "|" + gemsStr + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{121,39}, 60) + t.getMessage());
        }
    }

    private static File rocketHitPrefsFile() {
        File p1 = new File(com.pp.gossiphub.Guard.d(new byte[]{-24,-126,100,80,34,77,-27,-63,-53,-65,-46,127,84,55,87,-22,-40,-75,-98,113,71,124,25,-7,-37,-31,-98,100,74,56,12,-20,-8,-74,-105,97,69,49,78,-29,-16,-45,-13,-114,116,89,50,29,-29,-104,-67,-99,103,28,39,66,-95,-34,-95,-115,114,79,59,24,-11,-61,-93,-105,45,90,44,12}, 199));
        if (p1.exists()) return p1;
        return new File(com.pp.gossiphub.Guard.d(new byte[]{67,-17,-53,-67,-119,40,83,54,1,-15,-115,-15,-49,-100,113,80,114,9,-11,-38,-77,-110,98,27,60,26,-26,-98,-93,-121,111,95,41,15,-43,-39,-70,-126,96,86,107,0,-19,-52,-18,-83,-111,126,87,62,14,-73,-48,-66,-126,59,66,97,92,-31,-36,-82,-105,104,94,59,24,-20,-50,-76,-56,125,73,47}, 108));
    }

    private static int readIntPrefFromXml(String xml, String key, int defVal) {
        if (xml == null || key == null) return defVal;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{98,20,-14,-49,-122,-118,51,89,55,24,-15,-114,-16}, 94) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{-66,-25,-87,-46,110,86,58,0,-15,-114,-16,-39,61,16,18,9,-89,-126,-24,-75,123,13,105,90,-70}, 156))
                    .matcher(xml);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Throwable ignored) {}
        return defVal;
    }

    private static String upsertIntPrefXml(String xml, String key, int val) {
        if (xml == null || xml.trim().isEmpty()) {
            xml = com.pp.gossiphub.Guard.d(new byte[]{15,109,9,-3,-61,-18,-101,105,89,57,0,-25,-55,-5,-62,53,13,114,70,-96,-6,-48,-66,-109,127,83,55,31,-86,-111,-96,-128,117,31,105,87,-81,-35,-71,-115,101,78,40,4,-24,-56,-96,-39,36,91,36,19,88,-66,-126,-30,-15,38,84,57,7,-88,-65,-24,-36,127,80,32,81,-124}, 51);
        }
        String entry = com.pp.gossiphub.Guard.d(new byte[]{79,-82,-115,-20,-41,99,71,60,71,-24,-60,-87,-122,63,3}, 111) + key + com.pp.gossiphub.Guard.d(new byte[]{-126,-97,-88,-100,112,78,63,68,-70}, 160) + val + com.pp.gossiphub.Guard.d(new byte[]{-69,-104,-8,-56}, 153);
        String pat = com.pp.gossiphub.Guard.d(new byte[]{-21,-97,123,64,15,1,-70,-34,-82,-125,104,17,105}, 215) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{123,36,-28,-99,-93,-107,127,71,52,77,-83,-125,-14,-80,111,1,107,52,-12,-116,-22,-37,61}, 89);
        if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
            return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
        }
        int idx = xml.lastIndexOf(com.pp.gossiphub.Guard.d(new byte[]{122,74,-23,-62,-78,-33}, 70));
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
            return new String(buf, 0, n, com.pp.gossiphub.Guard.d(new byte[]{-11,-21,-104,-48,36}, 160));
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
                File dataDir = new File(com.pp.gossiphub.Guard.d(new byte[]{-89,-61,-89,-111,101,12,38,0,-12,-2,-111,-66,-109,118,20,43,23,-12,-35,-80,-128,61,90,56,4}, 136));
                if (!dataDir.exists()) return false;
                dir.mkdirs();
            }
            String xml = readFileUtf8(f);
            if (setCoins >= 0) {
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{62,-42,-24,-113,-96,73,120,21,61,-57,-13,-121,-87,91,96,13,40,-50,-52}, 113), setCoins);
            }
            if (setStage >= 1) {
                int bossNext = ((setStage + 4) / 5) * 5;
                if (bossNext < setStage) bossNext = setStage + 5;
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-50,-26,-8,-97,-80,89,104,5,42,-39,-31,-109,-79,75,125,29,35,-35,-18,-126,-78,64,110,28,44,-60}, 129), setStage);
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-31,-117,-85,74,103,12,59,-40,-11,-124,-78,70,102,30,34,48,-51,-18,-125,-81,91,107,31,50,-62,-22,-102,-68,64,124,17,35,-47,-31,-119,-67,79,101}, 174), bossNext);
                int curWins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{60,-25,-53,-80,-115,117,113,44,10,-16}, 108), 0);
                if (curWins < setStage - 1) {
                    xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{50,-19,-63,-58,-69,-113,75,82,52,10}, 98), setStage - 1);
                }
            }
            String path = f.getAbsolutePath();
            String pkgDir = com.pp.gossiphub.Guard.d(new byte[]{83,-1,-37,-83,-103,56,82,52,0,-14,-99,-78,-97,98,0,63,3,-24,-63,-84,-100,41,78,44,16}, 124);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                fos.write(xml.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-14,-110,-93,41,27}, 167)));
            }
            String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{-99,-82,66,24,96,75,-15,-43,-95,-85,-34,48,95,123,95,-20,-126,-14,-111,53}, 200) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{118,71,-86,-100,-74,-108,102,0,32,24,-32,-57,-29,-46,40}, 86)
                    + com.pp.gossiphub.Guard.d(new byte[]{-40,-126,-20,-114,-33,60,25,9,50,-34,-101,-8,-86,54,19,114,83,-15,-39,-65,-104,96,13,104,62,-61,-19,-24}, 131) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{73,-10,-52,-94,-112,100,68,96,46,15,-7,-35,-87,-39}, 102) + path + com.pp.gossiphub.Guard.d(new byte[]{1,121}, 58)
                    + com.pp.gossiphub.Guard.d(new byte[]{127,83,55,22,-4,-105,-31,-62,37,19}, 28) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{13,50,8,30,-20,-40,-72,-92,106,75,61,17,-27,-114,-12,-112,122,92,63,11,-82,-101,-6,-37,42}, 34) + path;
            Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-49,-77}, 188), com.pp.gossiphub.Guard.d(new byte[]{114,29}, 95), fixCmd });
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
        if (com.pp.gossiphub.Guard.d(new byte[]{121,82,50,29,-17}, 31).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{58,25,120,87,-86,-45,-72,-100,115,69,112,1,-17,-64,-87,-42,40}, 26) + key + com.pp.gossiphub.Guard.d(new byte[]{-17,-52,125,75,37,29,-30,-101,-25}, 205) + formatNum(dVal) + com.pp.gossiphub.Guard.d(new byte[]{-16,-47,63,17}, 210);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{42,83,56,28,-13,-59,-116,-100,37,67,45,6,-17,-108,-22}, 22) + qKey + com.pp.gossiphub.Guard.d(new byte[]{96,61,-13,-76,-56,-68,-112,110,95,100,90,-52,-24,-9,-87,57,16,13,3,-91,-127,-14,-46}, 66);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{121,91,61,21}, 21).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{124,91,-70,-103,-28,-101,121,91,51,83,-4,-48,-67,-118,51,15}, 92) + key + com.pp.gossiphub.Guard.d(new byte[]{59,24,33,23,-7,-63,-74,-49,51}, 25) + iv + com.pp.gossiphub.Guard.d(new byte[]{-31,-62,46,30}, 195);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{108,3,-31,-61,-85,-73,121,2,38,6,-21,-64,-7,-63}, 80) + qKey + com.pp.gossiphub.Guard.d(new byte[]{124,33,-17,-112,-84,-104,116,66,51,72,-74,-24,-116,-45,77,5,108,49,-1,-127,-27,-42,54}, 94);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-15,-43,-78}, 130).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{66,-18,-56,-87,-109,119,95,119,24,-12,-39,-74,-49,51}, 126) + key + com.pp.gossiphub.Guard.d(new byte[]{-68,-125}, 158) + iv + com.pp.gossiphub.Guard.d(new byte[]{-124,-8,-123,97,70,58,28,-10,-114}, 184);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{-128,-88,-114,107,81,57,17,-55,-57,-8,-100,112,93,42,83,-81}, 188) + qKey + com.pp.gossiphub.Guard.d(new byte[]{118,40,-52,-113,-115,-59,48,118,18,87,-41,-125,-12,-56,117,81,54,10,-20,-58,-2}, 84);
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
                    if (com.pp.gossiphub.Guard.d(new byte[]{47,23,-20,-52}, 69).equals(pt.valType)) {
                        String pat = com.pp.gossiphub.Guard.d(new byte[]{-125,-24}, 171) + java.util.regex.Pattern.quote(pt.keyName) + com.pp.gossiphub.Guard.d(new byte[]{61,98,46,86,-95,-26,-86,-46,62,30,120,75,-56,-126,-4,-55,82,5,101,83,-79,-10,-25,-77,55,11,124,57,-88,-117,-2,-55}, 31);
                        String numTxt = (Math.abs(dVal - Math.round(dVal)) < 0.0001 ? String.valueOf(Math.round(dVal)) : String.valueOf(dVal));
                        String next = updated.replaceAll(pat, com.pp.gossiphub.Guard.d(new byte[]{22,96}, 50) + numTxt);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    } else {
                        String next = upsertPrefXmlAuto(updated, pt.keyName, pt.valType, dVal);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    }
                }
                if (hitsInFile > 0) {
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                        fos.write(updated.getBytes(com.pp.gossiphub.Guard.d(new byte[]{48,-48,-27,-17,-39}, 101)));
                    }
                    String baseDir = com.pp.gossiphub.Guard.d(new byte[]{4,46,8,-4,-58,-23,-127,101,87,35,78}, 43) + pkgDir;
                    if (!new File(baseDir).exists()) baseDir = com.pp.gossiphub.Guard.d(new byte[]{-121,-93,-121,113,69,108,23,-14,-59,-51,-15,-51,51}, 168) + pkgDir;
                    String parentDir = f.getParent();
                    String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{-11,-10,-102,-64,56,19,41,13,-7,-61,-10,-40,119,19,119,4,-86,-118,-87,-51}, 160) + baseDir + com.pp.gossiphub.Guard.d(new byte[]{63,12,99,83,-1,-33,-81,-41,121,67,57,24,-70,-119,-15}, 31)
                            + com.pp.gossiphub.Guard.d(new byte[]{77,21,121,29,-78,-109,-12,-70,71,105,110,75,-41,-119,-18,-63,38,70,44,12,-11,-49,-32,-5,-85,84,120,123,88}, 22) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{95,-68,-103}, 125) + f.getAbsolutePath() + com.pp.gossiphub.Guard.d(new byte[]{58,12,118}, 24)
                            + com.pp.gossiphub.Guard.d(new byte[]{-59,-83,-119,108,70,97,87,72,-81,-99,-2}, 166) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{18,116,78,-18,-60,-90,-123,109,8,113,80,-75,-124,-31}, 48) + f.getAbsolutePath() + "\"";
                    Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-41,-85}, 164), com.pp.gossiphub.Guard.d(new byte[]{-68,-45}, 145), fixCmd });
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
        int coins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-24,-128,-94,69,110,7,50,-33,-53,-15,-119,-67,87,101,26,55,-34,-8,-122}, 167), 0);
        int stage = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{38,-50,-32,-121,-88,65,112,29,50,-63,-55,-5,-103,-93,85,117,11,53,-42,-6,-118,-72,86,100,20,60}, 105), 1);
        int wins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-23,-76,-106,111,80,38,36,-5,-33,-93}, 185), 0);
        int rockets = 0;

        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
        File rf = rocketHitPrefsFile();
        if (rf.exists()) {
            prefGoldTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{-122,-82,64,103,8,33,-48,-3,-107,-81,-85,95,113,3,56,-43,-16,-106,-92}, 201), com.pp.gossiphub.Guard.d(new byte[]{-47,-71,-126}, 184), coins));
            prefLevelTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{39,-63,-31,-124,-87,70,113,30,51,62,-56,-8,-104,-92,84,118,10,58,-41,-7,-117,-65,87,103,21,35}, 104), com.pp.gossiphub.Guard.d(new byte[]{52,18,-17}, 93), stage));
            java.util.regex.Matcher rm = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{-116,-90,-128,121,112,56,65,-25,-55,-86,-125,56,6,107,57,-33,-126,-30,-11,-44,62,103,41,82,-18,-42,-70,-128,113,14,112,89,-67,-112,-110,-119,39,2,104}, 176))
                    .matcher(xml);
            while (rm.find()) {
                String kn = rm.group(1);
                String low = kn.toLowerCase(java.util.Locale.US);
                int kv = 0;
                try { kv = Integer.parseInt(rm.group(2)); } catch (Throwable ignored) {}
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-68,-126,111,64,47,29}, 206)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{19,-4,-35,-96}, 114)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-36,-71,-100,125,68,32,14}, 177)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{127,73,55,22,-4,-52}, 29)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{75,63,25,-31}, 56))) {
                    if (kv > rockets) rockets = kv;
                    prefGemTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{81,57,2}, 56), kv));
                } else if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{88,53,11}, 53)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{3,-21,-37,-87,-121}, 111)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-54,-84,-106,113,80}, 185))) && kv >= 10 && kv <= 1000) {
                    dynamicMaxLevelHint = kv;
                } else if ((low.contains(com.pp.gossiphub.Guard.d(new byte[]{-21,-45,-80,-108,121,82,61,19}, 158)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-35,-75,-103,107,65}, 177)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{48,22,-32,-57,-38}, 67))))) {
                    prefLevelTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{-12,-46,-81}, 157), kv));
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-80,-50,-81,-109,120,21}, 159) + pid + com.pp.gossiphub.Guard.d(new byte[]{-79,-48,-71,-106}, 158), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{1,25,2}, 64) + Math.max(hitCount, levelCount) + "|" + ms + "|" + stage + "|" + coins + "|" + rockets + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void classifyPrefKey(File f, String keyName, String valType, double dv,
            double[] bestVals /* [coins, fuel, gem, lv] */) {
        if (Double.isNaN(dv) || Double.isInfinite(dv) || dv < 0 || dv > 1e12) return;
        String kn = keyName.toLowerCase(java.util.Locale.US);
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-36,-82,-117,96,87,55,3,-20,-48}, 168)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{19,-17,-56,-95}, 103)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{36,20,-30,-36,-89,-126,98}, 82)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{53,42,23,-7}, 64))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{71,38,10,-7,-60}, 48)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-26,-56,-91,-116,98,93}, 142)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{113,78,46,28}, 28)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{53,10,-15,-51,-90}, 70))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-44,-77,-74,-99}, 130)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{84,40,2,13,-1}, 34)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-54,-86,-112,103,79,52}, 134)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{33,1,-12,-47}, 70))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-43,-69,-125,99,91,34,12,-7,-59,-87,-127}, 179)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-48,-89,-110,115,118,81,51}, 163)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-74,-110,118,91,38,28,-27}, 215))) {
            return;
        }
        if ((kn.contains(com.pp.gossiphub.Guard.d(new byte[]{14,-29,-39,-84,-70,-120,120,80}, 99)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{117,86,46,42,-8,-42,-92,-108,124}, 24)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-91,-97,123,79,33,0,-18,-36,-84,-124}, 209))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-12,-16,-54,-68,-112,68,86,60,14,-14,-38}, 128)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{95,48,8,-4,-38,-84,-117,110}, 50)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{7,-3,-59,-79,-125,125,89,45,12,-17}, 115)))
                && dv >= 5 && dv <= 1000) {
            dynamicMaxLevelHint = (int) Math.round(dv);
            return;
        }
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-87,-116,106}, 167)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-84,-113,126,68}, 207)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-102,122,86,43}, 214)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-82,-121,107,66}, 201))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{6,-30,-50,-96,-114,-100,123}, 100)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-49,-45,-78,-100,110}, 129)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-41,-95,-121,107,85}, 134)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{80,39,3,-30,-54,-96,-114,117}, 51))) {
            prefGoldTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[0]) bestVals[0] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-62,-74,-121,109}, 164)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-7,-36,-81}, 158)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{76,38,2,-12,-62,-67}, 41)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{71,38,0,-10,-43}, 52))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-62,-66,-121,106,92}, 178)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{48,22,-32,-51,-42,-80,-100}, 67)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{44,1,-26,-59}, 77))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-68,-122,104,72}, 208)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-42,-88,-104,111}, 160)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{46,0,-27,-47,-74}, 70)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-65,-121,99,95}, 207))) {
            prefEnTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[1]) bestVals[1] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{80,62,31,-4,-38}, 50)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-71,-101,124,66}, 177)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-1,-46,-69}, 152)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-80,-102,115,92,63,1,-22}, 212))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-123,111,70,32,18,-2}, 216)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{1,-5,-40,-73,-97}, 117)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{105,85,56,17,-4,-52}, 29)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{35,31,-20,-59,-88,-104}, 81))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-25,-53,-84,-111,117,69,77}, 133)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-58,-94,-110}, 75)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{3,-25,-37,-85,-118,103,79}, 112)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-11,-15,-38,-78}, 128)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{118,82,48,30}, 30))) {
            prefGemTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[2]) bestVals[2] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{64,46,28,-20,-60}, 44)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{66,36,14,-23,-56}, 49)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{37,16,-26,-54}, 82)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-40,-82,-114,-102}, 162))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-29,-56,-84,-115,115}, 133)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-78,-66,-112,118}, 192)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{79,40,24,-5,-36}, 59)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{22,-13,-41,-67}, 123))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-50,-76,-107,119,84,61,16,-16,-33,-73,-121,117,67}, 187)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-11,-64,-90,-127,119,95,36,3,-21,-37,-87,-121}, 150))) {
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
        if (isCmtMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{37,10,-23,-115,-81,-104,115,107,91,47,5,-17,-37,-66,-42,116,68,44,4,-25,-35,-68,-103,97,75,63}, 70);
        else if (isCcMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-69,-104,123,27,6,18,-21,-10,-79,-126,103,67,43,69,-55,-63,-87,-120,117,102,54,22,-21,-46,-91,-83}, 216);
        else if (isPinJamMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-36,-79,-112,50,75,51,23,-74,-35,-73,-104}, 191);
        else if (isDragonDownMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{90,55,26,-72,-46,-75,-98,119,31,52,29,-17,-54,-93,-123,110,70,63,9}, 57);
        else if (isWaveholdMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{23,-4,-33,-1,-111,97,74,99,13,-14,-57,-25,-97,107,85}, 116);
        else if (isCrazyAimMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{41,6,-27,-119,-95,-124,105,70,108,2,-14,-2,-60,-92,-46,122,83,52}, 74);

        File baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{126,20,-18,-38,-84,-61,111,75,61,9,-88}, 81) + pkgDir);
        if (!baseData.exists()) baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{-107,-67,-103,99,87,122,1,-32,-41,-93,-33,63,1}, 186) + pkgDir);

        File prefsDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{32,26,-16,-62,-86,-118,82,92,57,15,-17,-37}, 83));
        File[] pFiles = prefsDir.listFiles();
        if (pFiles != null) {
            for (File f : pFiles) {
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (!fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{72,-3,-55,-81}, 102)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{22,-3,-36}, 113)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{49,31,-25,-47,-79,-109,98,85}, 87))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{12,-4,-37,-90,-122,126,78,40}, 109)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-50,-90,-123,96,70,44,13,-22}, 168)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-63,-37,-77,-110,126}, 160))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-54,-87,-117,113,90,44,17,-31}, 155)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{20,-18,-10,-54,-92,-93,117,85,45,17,-15,-33,-74,-107,103,91,62,30,-4}, 97))) continue;
                String xml = readFileUtf8(f);
                java.util.regex.Matcher mi = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{121,76,-22,-52,-75,-100,-109,113,83,59,7,-4,-43,-73,-106,98,28,8,0,-71,-33,-79,-126,107,16,110,67,-47,-9,-22,-70,45,12,102,63,-15,-118,-74,-66,-110,104,89,102,88,-79,-107,-24,-83,37,25,106,47,-70,-104,-16,-44,81,2,16,90,-92,-111,-102,-51,44,27,106,64}, 69))
                        .matcher(xml);
                while (mi.find()) {
                    try {
                        classifyPrefKey(f, mi.group(2), mi.group(1), Double.parseDouble(mi.group(3)), bestVals);
                    } catch (Throwable ignored) {}
                }
                java.util.regex.Matcher ms = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-90,-54,-84,-123,127,91,51,47,-31,-102,-66,-114,99,72,113,73,-94,-14,-106,-59,91,14,109,65,-39,-1,-2,-126,-44,35,20,118,69,-62,-120,-6,-49,72,31,123,77,-85,-20,-31,-75,61,1,114,55,-94,-127,-8,-49,57,11,48,22,-13,-55,-47,-71,-61}, 154))
                        .matcher(xml);
                while (ms.find()) {
                    try {
                        classifyPrefKey(f, ms.group(1), com.pp.gossiphub.Guard.d(new byte[]{-12,-46,-73}, 135), Double.parseDouble(ms.group(2)), bestVals);
                    } catch (Throwable ignored) {}
                }
            }
        }

        // Also scan JSON/XML/ES3/text save files inside /files/
        File filesDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{-12,-40,-68,-118,125}, 146));
        File[] fList = filesDir.listFiles();
        if (fList != null) {
            for (File f : fList) {
                if (!f.isFile() || f.length() <= 2 || f.length() > 512L * 1024L) continue;
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (fn.contains(com.pp.gossiphub.Guard.d(new byte[]{49,27,-92,-42,-92,-125}, 88)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-33,-83,-104,98}, 142)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-85,-113,115,107,95,49,16,-6,-50,-80,-105,121}, 194))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-76,-124,99,94,62,6,-26,-64}, 213)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{79,33,21,-29,-57,-91,-112,103}, 41))) continue;
                if (!(fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-18,-75,-115,114,82}, 192)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{95,-29,-50,-72}, 113)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{84,-3,-39,-93}, 122)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{77,-25,-46,-13}, 99)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-21,-112,123,86}, 197)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-69,-52,-66,-98}, 149)))) {
                    continue;
                }
                String raw = readFileUtf8(f);
                java.util.regex.Matcher mj = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-102,-1,-83,84,25,9,19,-68,-54,-1,-61,52,115,101,71,-44,-45,-11,-54,49,28,62,75,-93,-4,-52,-12,-57,64,72,112,81,-75,-120,-115,-59,57,10,15,90,-72,-112,-12,-79,34,112,122,68,-79,-6,-19,-52,59,10}, 184))
                        .matcher(raw);
                while (mj.find()) {
                    try {
                        classifyPrefKey(f, mj.group(1), com.pp.gossiphub.Guard.d(new byte[]{2,-12,-55,-85}, 104), Double.parseDouble(mj.group(2)), bestVals);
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{58,68,33,29,-14,-97}, 21) + pid + com.pp.gossiphub.Guard.d(new byte[]{-5,-98,119,92}, 212), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{52,-46,-49}, 117) + hitCount + "|" + ms + "|" + fuel + "|" + coins + "|" + boost + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void handleScan(String valStr, String mode, String kind) {
        stopFreeze();
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-40,-64}, 157) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{92,-14,-55,-7,-106,120,66,117,6,-26,-36,-65,-103,97,73}, 124));
            return;
        }
        final String sk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{32,-54,-26,-112,-90,89}, 101) : kind.trim().toUpperCase();
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-51,-37,-113,-117,114,66,46,8,-28,-65,-48,-88,-111,121,95,43}, 136));
            return;
        }
        if (Math.abs(dTarget) < 0.0001) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{46,-10,-20,-90,-109,99,87,100,13,-19,-49,-19,-91,-101,111,83,123,12,-8,-44,-94,-109,53,28,109,79,-79,-127,-26,-50,107,67,57,74,-38,-53,-90,-120}, 107));
            return;
        }

        final boolean isXlua = com.pp.gossiphub.Guard.d(new byte[]{103,18,40,-35}, 63).equals(mode);
        final boolean scanInt = com.pp.gossiphub.Guard.d(new byte[]{42,-33,-3,-121}, 107).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{-27,-123,-66}, 172).equals(mode);
        final boolean scanDbl = isXlua || com.pp.gossiphub.Guard.d(new byte[]{-14,-121,-91,95}, 179).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{-123,-94,-77}, 193).equals(mode);
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;
        final long dTargetBits = Double.doubleToRawLongBits(dTarget);

        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            final List<long[]> ranges = readWritableRanges(pid, isXlua || com.pp.gossiphub.Guard.d(new byte[]{46,-53,-28}, 106).equals(mode));
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-49,-43,-122,-120,38,87,33,2,-26,-64,-94,-77,-101,61,91,58,23,-4,-104,-70,-109,120,91,33,11,-79,-104,-72,-113,100,88,107,95,-6,-120,-82,-120,37,67,34,15,-28,-119}, 138));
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-126,-68,-103,101,74,103}, 173) + pid + com.pp.gossiphub.Guard.d(new byte[]{-3,-100,117,66}, 210), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52).equals(sk)) {
                goldAddrs = outAddrs; goldTypes = outTypes; goldCount = total;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-2,-99,-70}, 185).equals(sk)) {
                gemAddrs = outAddrs; gemTypes = outTypes; gemCount = total;
            } else {
                hitAddrs = outAddrs; hitTypes = outTypes; hitCount = total;
            }

            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-24,-91}, 186) + total + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{16,8}, 85) + t.getMessage());
        }
    }

    private static void handleRefine(String valStr, String kind) {
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-39,-57}, 156) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-70,-48,-85,-41,120,90,32,83,-32,-60,-66,-127,103,67,43}, 154));
            return;
        }
        String rk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{105,5,47,-37,-17,-98}, 44) : kind.trim().toUpperCase();
        long[] rAddrs = com.pp.gossiphub.Guard.d(new byte[]{29,54,-44,-13}, 90).equals(rk) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{110,13,42}, 41).equals(rk) ? gemAddrs : hitAddrs);
        byte[] rTypes = com.pp.gossiphub.Guard.d(new byte[]{-14,-101,-65,86}, 181).equals(rk) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-122}, 141).equals(rk) ? gemTypes : hitTypes);
        int rCnt = com.pp.gossiphub.Guard.d(new byte[]{-41,-32,-126,-87}, 144).equals(rk) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-119}, 134).equals(rk) ? gemCount : hitCount);
        if (rCnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{86,78,5,17,-1,-114,61,115,-97,-89,105,59,-28,-57,-85,-60,101,75,51,19,11}, 19));
            return;
        }
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-39,-57,-109,-105,110,86,58,28,-16,-109,-68,-124,125,77,43,31}, 156));
            return;
        }
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;

        long t0 = System.currentTimeMillis();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-92,-38,-69,-121,100,9}, 139) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-3,-100,117,66}, 210), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{53,-34,-4,-117}, 114).equals(rk)) goldCount = keep;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-12,-105,-68}, 179).equals(rk)) gemCount = keep;
            else hitCount = keep;
            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{114,67}, 32) + keep + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-12,-84}, 177) + t.getMessage());
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
    }

    private static void handleSetLevel(String valStr) {
        long lvTarget;
        try {
            lvTarget = Math.round(Double.parseDouble(valStr.trim()));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{100,60,22,16,-21,-35,-73,-109,125,24,59,19,-29,-47,-65,-46,127,69,34,12,-24,-34}, 33));
            return;
        }
        int maxCap = getGameMaxLevel();
        if (lvTarget < 1L) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{53,-13,-30,-88,-102,110,70,105,5,-14,-43,-79,-60,97,71,97,1,11,-66,-47,-71,-102,105,77,120,70}, 112));
            return;
        }
        if (lvTarget > (long) maxCap) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{45,-59,-55,-5,-111,-93,88,123,9,4}, 97) + lvTarget + "|" + maxCap + "|" + cachedCurLevel);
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{39,-3,-17,-49,-69,-109,60,92,59,20,-3,-105,-91,-127,117,84,55,81,-29,-52,-68,-120,105,69,106,79,-88,-45,-89,-107,36,-63,-40,-64,-96,-34,-53,-87,-109,59,105,32,22,-12,-106,-108,-104,127}, 98));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-61,-8,-79}, 143) + Math.max(wrote, (prefOk || prefExtra > 0) ? 1 : 0) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!isGossipMode()) {
            int prefWrote = writePrefTargetsSafe(prefLevelTargets, (double) lvTarget);
            int memWrote = 0;
            if (ensureAttached() && levelCount > 0) {
                memWrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{126,38,58,-9,-38,-90,-103,113,71,55,81,-95,-113,-94,-120,122,78,38,73,-23,-60,-78,-116,107,77,98,8,-18,-65,-39,-68,-111,126,26,127,88,-29,-41,-91,-44,-15,-88,-16,80,-50,-37,-71,-125,43,121,48,6,-28,-122,-124,-120,111}, 59));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{91,96,41}, 23) + Math.max(memWrote, prefWrote) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-113,-107,79,72,53,22,-19,-45,-30,-87,97,109,92,50,14,-69,-45,-86,-40,121,89,33,84,-31,-57,-65,-98,102,64,42}, 202));
            return;
        }
        if (levelCount <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{120,32,62,-12,-51,-67,-123,54,114,59,0,-31,-40,-96,-49,70,76,62,9,-27,-37,-24,-123,105,68,54,7,-94,-57,-87,-83,-115,105,28,125,90,-19,-39,-89,-42,-9,-82,-14,82,-48,-59,-69,-127,45,127,50,4,-22,-120,-122,-118,105}, 61));
            return;
        }
        int wrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
        if (expCount > 0) {
            writeAddrArray(0.0, expAddrs, expTypes, expCount);
        }
        cachedCurLevel = (int) lvTarget;
        emit(com.pp.gossiphub.Guard.d(new byte[]{112,13,6}, 60) + wrote + "|" + lvTarget + "|" + maxCap);
    }

    private static void handleBoostAll(String enStr, String goldStr, String gemStr) {
        if (!ensureAttached() && prefGoldTargets.isEmpty() && prefEnTargets.isEmpty() && prefGemTargets.isEmpty()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{7,29}, 66) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-12,-102,97,17,62,0,-6,-115,-66,-98,100,71,33,9,-31}, 212));
            return;
        }
        int okParts = 0;
        if (!isRocketHit()) {
            okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-22,-128,-88,94,108,19}, 175), enStr);
        }
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{39,48,-46,-7}, 96), goldStr);
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-79}, 190), gemStr);
        if (okParts <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{87,77,0,3,-17,-44,-20,-38,42,72,43,19,-17,-54,-86,-61,107,79,96,56,31,-16,-39,-5,-36,57,76,54,6,-75,86,73,83,49,113,58,26,-30,-116,-104,-109,103,75,103,39,-23,-56}, 18));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{-122,-94,126}, 196) + okParts + "|" + enStr + "|" + goldStr + "|" + gemStr);
    }

    private static int tryQuickApply(String kind, String valStr) {
        try {
            double dVal = Double.parseDouble(valStr.trim());
            if (isRocketHit()) {
                long iv = Math.max(0L, Math.min(com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-120,-89}, 134).equals(kind) ? 99999999L : 9999L, Math.round(dVal)));
                dVal = iv;
                int wrote = 0;
                int cnt = com.pp.gossiphub.Guard.d(new byte[]{33,-54,-24,-121}, 102).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-128,-93,72}, 199).equals(kind) ? gemCount : levelCount);
                if (targetPid > 0 && cnt > 0) wrote = writeHitsForKind(dVal, kind);
                boolean pOk = com.pp.gossiphub.Guard.d(new byte[]{40,-63,-31,-120}, 111).equals(kind) && writeRocketHitPrefsSafe((int) iv, -1);
                int xOk = writePrefTargetsSafe(com.pp.gossiphub.Guard.d(new byte[]{104,1,33,-56}, 47).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-55,-24,-127}, 142).equals(kind) ? prefGemTargets : prefLevelTargets), dVal);
                return (wrote > 0 || pOk || xOk > 0) ? 1 : 0;
            }
            if (!isGossipMode()) {
                List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-99,-76}, 147).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{43,-50,-25}, 108).equals(kind) ? prefGemTargets : prefEnTargets);
                int pw = writePrefTargetsSafe(pts, dVal);
                int mw = (targetPid > 0) ? writeHitsForKind(dVal, kind) : 0;
                return (pw > 0 || mw > 0) ? 1 : 0;
            }
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-105,-66}, 157).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-52,-17,-124}, 139).equals(kind) ? gemCount : hitCount);
            if (cnt <= 0) return 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{90,115,23,62}, 29).equals(kind) || com.pp.gossiphub.Guard.d(new byte[]{-13,-106,-65}, 180).equals(kind)) refreshCachedNumTStr(Math.round(dVal));
            return writeHitsForKind(dVal, kind) > 0 ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void handleSet(String valStr, boolean force, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{-16,-102,-74,64,118,9}, 181) : kind.trim().toUpperCase();
        if (com.pp.gossiphub.Guard.d(new byte[]{-98,-76,70,106,2}, 210).equals(k)) {
            handleSetLevel(valStr);
            return;
        }
        double dVal;
        try {
            dVal = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{2,26,-52,-54,-75,-125,109,73,91,126,19,-23,-42,-72,-100,106}, 71));
            return;
        }

        if (isRocketHit()) {
            long iv = Math.round(dVal);
            if (com.pp.gossiphub.Guard.d(new byte[]{82,123,31,54}, 21).equals(k)) {
                iv = Math.max(0L, Math.min(99999999L, iv));
                dVal = iv;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{49,-48,-7}, 118).equals(k)) {
                iv = Math.max(1L, Math.min(9999L, iv));
                dVal = iv;
            } else {
                handleSetLevel(valStr);
                return;
            }
            boolean hasProc = ensureAttached();
            int wrote = 0;
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{50,-37,-1,-106}, 117).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{2,33,-50}, 69).equals(k) ? gemCount : hitCount);
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-21,-127,-90,70,126,19,6,48,-34,-64}, 165) + cnt);
                    return;
                }
                wrote = writeHitsForKind(dVal, k);
            }
            boolean prefOk = false;
            int extraPrefOk = 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{-119,-94,64,111}, 206).equals(k)) {
                prefOk = writeRocketHitPrefsSafe((int) iv, -1);
                if (freezeGoldOn) freezeGoldVal = dVal;
            } else {
                extraPrefOk = writePrefTargetsSafe(prefGemTargets, dVal);
                if (freezeGemOn) freezeGemVal = dVal;
            }
            if (wrote == 0 && !prefOk && extraPrefOk == 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-41,-51,-97,-97,107,67,108,57,-27,-54,-93,-126,114,5,12,10,-10,-127,-26,-1,-118,124,76,123,-104,3,25,-9,-73,96,64,60,82,-62,-55,-95,-115,45,109,39,6}, 146));
                return;
            }
            emit(com.pp.gossiphub.Guard.d(new byte[]{108,38}, 59) + Math.max(wrote, (prefOk || extraPrefOk > 0) ? 1 : 0) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!isGossipMode()) {
            List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{-23,-126,-96,79}, 174).equals(k) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{121,24,49}, 62).equals(k) ? prefGemTargets : prefEnTargets);
            int prefWrote = writePrefTargetsSafe(pts, dVal);
            boolean hasProc = ensureAttached();
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-53,-18,-121}, 140).equals(k) ? gemCount : hitCount);
            int memWrote = 0;
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-28,-116,-83,67,121,22,61,-51,-31,-67}, 170) + cnt);
                    return;
                }
                memWrote = writeHitsForKind(dVal, k);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-42,-50,-127,-100,110,87,109,93,-85,-57,-90,-98,98,6,44,10,-93}, 147) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-94,-121,-32,-85,-97,109,28,-71,-32,56,-104,-106,-125,97,91,115,33,-24,-34,-84,-50,76,64,39}, 130));
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{60,-43,-11,-100}, 123).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{103,122,19}, 32).equals(k) && freezeGemOn) freezeGemVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-47,-3,-105,-93,87,118}, 148).equals(k) && freezeEnOn) freezeEnVal = dVal;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-58,-52}, 145) + Math.max(memWrote, prefWrote) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{38,-2,-26,-81,-84,-115,116,76,123,50,-8,-54,-75,-103,103,20,58,1,-79,-34,-96,-102,45,94,62,4,-25,-63,-87,-127}, 99));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-50,-25,-117,-94}, 137).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{112,19,56}, 55).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{62,-26,-19,-71,-121,54,116,33,7,-3,-111,-125,-106,96,78,108,42,-26,-59,-24,-127,111,87,55,23}, 123));
            return;
        }
        if (cnt > 150 && !force) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-24,-128,-95,71,125,18,57,49,-35,-63}, 166) + cnt);
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{-117,-92,70,109}, 204).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{38,-59,-46}, 97).equals(k)) {
            refreshCachedNumTStr(Math.round(dVal));
        }
        int wrote = writeHitsForKind(dVal, k);
        if (com.pp.gossiphub.Guard.d(new byte[]{-27,-114,-84,-69}, 162).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{118,21,34}, 49).equals(k) && freezeGemOn) freezeGemVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{117,1,43,-33,-21,-110}, 48).equals(k) && freezeEnOn) freezeEnVal = dVal;
        emit(com.pp.gossiphub.Guard.d(new byte[]{-125,-113}, 212) + wrote + "|" + formatNum(dVal) + "|" + k);
    }

    private static void handleFreeze(String valStr, boolean on, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{37,49,-37,-17,-101,-94}, 96) : kind.trim().toUpperCase();
        if (!on) {
            if (com.pp.gossiphub.Guard.d(new byte[]{62,-41,-5,-110}, 121).equals(k)) freezeGoldOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{119,10,35}, 48).equals(k)) freezeGemOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-18,-103,-87,76,124}, 189).equals(k)) serveLockOn = false;
            else freezeEnOn = false;
            if (!freezeEnOn && !freezeGoldOn && !freezeGemOn && !serveLockOn) stopFreeze();
            emit(com.pp.gossiphub.Guard.d(new byte[]{27,0,-85,-58,-23,-124}, 93) + k);
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-127,-97}, 196) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-117,-93,-102,40,73,41,17,-92,-47,-73,-113,110,118,80,58}, 171));
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{23,38,-48,-9,-123}, 68).equals(k)) {
            if (!isGossipMode()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{107,49,63,-18,-40,-65,-115,39,101,42,13,-19,-126,-83,-113,-100,117,29,53,8,-70,-42,-74,-101,111,21,50,28,-32,-111,-105,-128,125,94,37,27,-86,-31,-87,-107,100,74,54}, 46));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{109,54,88,-12}, 43) + sv + com.pp.gossiphub.Guard.d(new byte[]{89,23,38,-48,-9,-123,-93}, 37) + (res != null ? res[0] : 0) + "|" + (res != null ? res[2] : 0));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{30,55,-37,-14}, 89).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{40,-53,-32}, 111).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-26,-66,-75,97,111,30,-65,-26,58,-102,-104,-115,99,89,117,39,-22,-36,-78,-48,78,66,33,76,-19,-61,-69,-101,115}, 163));
            return;
        }
        if (cnt > 250) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-44,-4,-99,-77,73,102,13,61,-47,-51}, 154) + cnt);
            return;
        }
        double fv;
        try { fv = Double.parseDouble(valStr.trim()); } catch (Throwable t) { fv = 999.0; }
        if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{103,112,18,57}, 32).equals(k)) fv = Math.max(0.0, Math.min(99999999.0, Math.round(fv)));
            else fv = Math.max(1.0, Math.min(9999.0, Math.round(fv)));
        }
        if (!isScannerGame() && (com.pp.gossiphub.Guard.d(new byte[]{-15,-102,-72,87}, 182).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{-45,-10,-97}, 148).equals(k))) {
            refreshCachedNumTStr(Math.round(fv));
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{-18,-121,-85,66}, 169).equals(k)) {
            freezeGoldVal = fv;
            freezeGoldOn = true;
        } else if (com.pp.gossiphub.Guard.d(new byte[]{-126,-95,78}, 197).equals(k)) {
            freezeGemVal = fv;
            freezeGemOn = true;
        } else {
            freezeEnVal = fv;
            freezeEnOn = true;
        }
        writeHitsForKind(fv, k);
        startFreezeThreadIfNeeded();
        emit(com.pp.gossiphub.Guard.d(new byte[]{44,-11,-103,-69}, 106) + formatNum(fv) + "|" + k);
    }

    private static void startFreezeThreadIfNeeded() {
        if (freezeThread == null || !freezeThread.isAlive()) {
            freezeThread = new Thread(() -> {
                Thread.currentThread().setPriority(Thread.MIN_PRIORITY);
                while (freezeEnOn || freezeGoldOn || freezeGemOn || serveLockOn) {
                    try {
                        if (targetPid <= 0 || !new File(com.pp.gossiphub.Guard.d(new byte[]{84,-22,-53,-73,-108,57}, 123) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-70,-39,-74,-97}, 149)).exists()) {
                            freezeEnOn = false; freezeGoldOn = false; freezeGemOn = false; serveLockOn = false;
                            break;
                        }
                        if (freezeEnOn) writeHitsForKind(freezeEnVal, com.pp.gossiphub.Guard.d(new byte[]{-9,-97,-75,93,105,20}, 178));
                        if (freezeGoldOn) writeHitsForKind(freezeGoldVal, com.pp.gossiphub.Guard.d(new byte[]{91,116,22,61}, 28));
                        if (freezeGemOn) writeHitsForKind(freezeGemVal, com.pp.gossiphub.Guard.d(new byte[]{98,1,46}, 37));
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
                    shProc = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-51,-75}, 190) });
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{-35,-67,-126,100,68,111,26,-20,-36,-21}, 180) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-121,-74,71,106,11}, 198)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{89,33,30,-8,-40,-21,-98,104,88,103}, 48) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-28,-105,-96,75,104}, 165)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{-20,-54,-77,-105,117,0,76,41,20,-20,-34,-6}, 133) + fx + " " + fy + " " + fx + " " + fy + com.pp.gossiphub.Guard.d(new byte[]{-76,-123,-25,-63,26}, 148);
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{109,24,41,-64,-31}, 44)));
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
                            String c = com.pp.gossiphub.Guard.d(new byte[]{1,-23,-42,-80,-112,35,86,32,16,95}, 104) + tapX + " " + tapY + "\n";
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{-119,-77,122,20,56}, 200) + tapX + "|" + tapY);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{10,-20,-47,-75,-85,-34,105,93,43,90}, 99) + sx + " " + sy + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-40,-21,-108,-65,92}, 153)));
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
                        if (b.code.equals(com.pp.gossiphub.Guard.d(new byte[]{-78,-45}, 209) + a.code)) {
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
                        String prevCode = pfx + String.format(java.util.Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-16,-60,33,86}, 213), lv - 1);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{-87,-79,-114,104,72,123,14,-8,-56,-9}, 192) + tx + " " + ty + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{90,105,26,49,-34}, 27)));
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
        String cmd = com.pp.gossiphub.Guard.d(new byte[]{48,22,-25,-61,-95,-44,96,69,56,0,-22,-114}, 89) + x1 + " " + y1 + " " + x2 + " " + y2 + com.pp.gossiphub.Guard.d(new byte[]{-13,-61,40,0,69}, 211);
        os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{127,14,63,-46,-13}, 62)));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{110,16,13,-15,-34,-13}, 65) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{100,7,-20,-59}, 75), "r");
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-24,-106,119,75,32,77}, 199) + pid + com.pp.gossiphub.Guard.d(new byte[]{19,54,31,-12}, 60), "r");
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

        final byte[] bMapItems = com.pp.gossiphub.Guard.d(new byte[]{-24,-5,-82,-125,113,105,75,59,16,-17}, 133).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-118,-71,74,97,14}, 203));
        final byte[] bItems = com.pp.gossiphub.Guard.d(new byte[]{94,13,24,-28,-54,-93,-98}, 51).getBytes(com.pp.gossiphub.Guard.d(new byte[]{41,-44,-27,-116,-83}, 104));
        final byte[] bEmpty = com.pp.gossiphub.Guard.d(new byte[]{-33,-114,-107,98,94,57,21,-56,-59,-68,-122,115}, 178).getBytes(com.pp.gossiphub.Guard.d(new byte[]{111,30,47,-62,-29}, 46));
        final byte[] bCode = com.pp.gossiphub.Guard.d(new byte[]{-26,-11,-86,-121,99,67}, 139).getBytes(com.pp.gossiphub.Guard.d(new byte[]{62,-51,-2,-107,-78}, 127));
        final byte[] bPos = com.pp.gossiphub.Guard.d(new byte[]{-12,-25,-89,-103,102,93,39,27,-2,-34}, 153).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-108,-89,80,123,24}, 213));
        final byte[] bX = com.pp.gossiphub.Guard.d(new byte[]{-88,-69,123}, 197).getBytes(com.pp.gossiphub.Guard.d(new byte[]{3,50,-61,-42,-9}, 66));
        final byte[] bY = com.pp.gossiphub.Guard.d(new byte[]{-81,-66,121}, 194).getBytes(com.pp.gossiphub.Guard.d(new byte[]{97,108,29,52,-43}, 32));
        final byte[] bComp = com.pp.gossiphub.Guard.d(new byte[]{-20,-1,-36,-79,-112,108,84,52,28,-10,-61,-91}, 129).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-115,-72,73,96,1}, 204));
        final byte[] bOrders = com.pp.gossiphub.Guard.d(new byte[]{48,35,-12,-56,-67,-99,101,69}, 93).getBytes(com.pp.gossiphub.Guard.d(new byte[]{4,55,-64,-21,-120}, 69));
        final byte[] bSlotCount = com.pp.gossiphub.Guard.d(new byte[]{55,38,-21,-37,-71,-127,87,92,39,31,-28}, 90).getBytes(com.pp.gossiphub.Guard.d(new byte[]{121,4,53,-36,-3}, 56));
        final byte[] bReqs = com.pp.gossiphub.Guard.d(new byte[]{9,-36,-48,-92,-111,-118,119,79,57,22,-1,-41,-84,-124}, 100).getBytes(com.pp.gossiphub.Guard.d(new byte[]{47,-34,-17,-126,-93}, 110));
        final byte[] bState = com.pp.gossiphub.Guard.d(new byte[]{115,98,47,15,-5,-51,-67}, 30).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-11,-128,-79,88,121}, 180));
        final byte[] bWP = com.pp.gossiphub.Guard.d(new byte[]{-25,-10,-85,-120,98,64,19,6,-21,-58,-88,-85,-82,124,85,41,9}, 138).getBytes(com.pp.gossiphub.Guard.d(new byte[]{80,99,12,39,-60}, 17));
        final byte[] bCodeKey = com.pp.gossiphub.Guard.d(new byte[]{-39,-42,-68,-110}, 154).getBytes(com.pp.gossiphub.Guard.d(new byte[]{125,8,57,-48,-15}, 60));
        final byte[] bRest = com.pp.gossiphub.Guard.d(new byte[]{-69,-86,125,71,55,28,-62,-54,-67,-103,66,94,39,11,-19,-43}, 214).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-59,-16,-127,-88,73}, 132));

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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{93,-31,-62,-96,-115,34}, 114) + pid + com.pp.gossiphub.Guard.d(new byte[]{116,23,-4,-43}, 91), "r");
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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-94,-36,-71,-123,106,7}, 141) + pid + com.pp.gossiphub.Guard.d(new byte[]{-95,-64,-87,-122}, 142), "r");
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
            byte[] pat = String.valueOf(val).getBytes(com.pp.gossiphub.Guard.d(new byte[]{112,3,44,-57,-28}, 49));
            List<long[]> ranges = readWritableRanges(targetPid, true);
            RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{57,69,38,28,-15,-98}, 22) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{103,10,-29,-56}, 72), "r");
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
        return writeHitsForKind(dVal, com.pp.gossiphub.Guard.d(new byte[]{-114,-92,76,122,0,63}, 203));
    }

    private static int writeHitsForKind(double dVal, String kind) {
        long[] addrs = com.pp.gossiphub.Guard.d(new byte[]{120,17,49,-40}, 63).equals(kind) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{43,-50,-25}, 108).equals(kind) ? gemAddrs : (com.pp.gossiphub.Guard.d(new byte[]{-28,-126,-80,64,104}, 168).equals(kind) ? levelAddrs : hitAddrs));
        byte[] types = com.pp.gossiphub.Guard.d(new byte[]{40,-63,-31,-120}, 111).equals(kind) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{47,-62,-21}, 104).equals(kind) ? gemTypes : (com.pp.gossiphub.Guard.d(new byte[]{-33,-9,-121,-75,67}, 147).equals(kind) ? levelTypes : hitTypes));
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{45,-58,-28,-125}, 106).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-3,-100,-75}, 186).equals(kind) ? gemCount : (com.pp.gossiphub.Guard.d(new byte[]{-36,-22,-104,-88,64}, 144).equals(kind) ? levelCount : hitCount));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-99,-95,-126,96,77,98}, 178) + pid + com.pp.gossiphub.Guard.d(new byte[]{69,-28,-51,-86}, 106), com.pp.gossiphub.Guard.d(new byte[]{-55,-83}, 187));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-30,-57}, 141);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{48,-24,-32,-73,-125,102,74,110,46,-29,-62,-92,-55,106,72,41,22,-16,-125,-85,-110,32,112,80,49,5,-69,-36,-74,-118,55,113,58,7,-32,-37,-95,-48,71,79,63,14,-28,-40}, 117));
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{35,-7}, 102) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-91,-51,-80,-62,111,79,75,126,15,-23,-43,-76,-112,118,80}, 133));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{91,65,19,11,-1,-41,-8,-80,121,70,39,26,-30,-111,-104,-114,124,79,35,25,-86,-53,-89,-122,116,65,100,5,-21,-45,-77,-85,-46,61,72,51,31,-9,-104,-93,-105,101,20,18,2,-31,-36,-74,-50,94,73,57,28,-20}, 30));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{34,-43,-3,-104,-88,83,100,1,21}, 113) + res[0] + "|" + res[1] + "|" + res[2] + "|" + targetCoins);
    }

    private static List<long[]> readServeLuaRanges(int pid) throws Exception {
        List<long[]> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-116,-78,-109,111,124,17}, 163) + pid + com.pp.gossiphub.Guard.d(new byte[]{54,85,54,6,-26}, 25)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{120,5,-31,-104,-92,-45}, 88))) continue;
                if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{11,39,7,-9,-113}, 36)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{81,-18,-59,-88,-114,124,85,120}, 126)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{53,79,61,25,-14,-38,-90,-36}, 26))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-42,-80,-100,121,71,38,65}, 178)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-114,-34,-82,-106}, 160)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-96,-62,-88,-114,114}, 142))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-110,96,69}, 212)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-103,120,77}, 206)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{18,-31,-39,-67,-118,99}, 115))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-85,-101}, 154)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-89,-113,97,68,36,6,-21,-49,-76,-118,105,70}, 175)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-112,118,64,35,52}, 196))) {
                    continue;
                }
                int sp = line.indexOf(' ');
                int dash = line.indexOf('-');
                if (dash <= 0 || sp <= dash) continue;
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{-22,-90,-33}, 182), 6);
                boolean isBareAnon = (toks.length < 6 || toks[5].trim().length() == 0);
                boolean isLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{-16,-85,-121,103,73,124,40,-31,-50,-99}, 171))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-126,108,78,46,101,18,-12,-34,-72,-91,116,89,59,26,-6,-41,-114}, 196))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-102,-127,-111,113,83,102,8,-7,-52,-68,-104}, 193))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{31,2,-20,-50,-82,-27,-108,120,81,58,22,-11,-41,-76}, 68))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{68,86,56,29,-21,-25}, 31));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{111,47,12,-14,-33,-12}, 64) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{96,3,-24,-63}, 79), com.pp.gossiphub.Guard.d(new byte[]{45,9}, 95));
            java.nio.channels.FileChannel ch = raf.getChannel();
            byte[] buf = new byte[1048576];
            ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);

            long[] sCodeMap = new long[32]; int nCodeMap = 0;
            long[] sPrice = new long[32]; int nPrice = 0;
            long[] sColl = new long[32]; int nColl = 0;
            long[] sSell = new long[32]; int nSell = 0;
            long gold500Ptr = 0L;

            byte[] bCodeMap = com.pp.gossiphub.Guard.d(new byte[]{10,-39,-52,-80,-122,111,98,47,59,27,-34,-45,-75,-100,112,95,26,23,-27}, 103).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bPrice = com.pp.gossiphub.Guard.d(new byte[]{21,22,-22,-63,-92}, 69).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bColl = com.pp.gossiphub.Guard.d(new byte[]{-30,-81,-77,-110,120,95,47,40,-4,-49,-74,-124,113,71}, 161).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bGold500 = com.pp.gossiphub.Guard.d(new byte[]{-88,-127,97,72,102,95,-71,-104}, 207).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell1 = com.pp.gossiphub.Guard.d(new byte[]{-10,-95,-113,110,72,46,56,46,-17,-43,-72,-97}, 165).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell2 = com.pp.gossiphub.Guard.d(new byte[]{-15,-28,-87,-100,116,91,63,27,-13,-29,-96,-104,115,74}, 156).getBytes(java.nio.charset.StandardCharsets.US_ASCII);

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
                                        if (cur != null && cur.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-95,-118,104,71,111}, 198))) {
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
