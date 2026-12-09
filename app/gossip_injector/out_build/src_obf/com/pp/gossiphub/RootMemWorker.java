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
    private static volatile String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{-19,-58,-69,-108,111,85,44,2,-16,-61,-81,-83}, 138);
    private static volatile String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{-75,-102,121,29,63,20,-30,-56,-85,-118,109,70,47,26,-90,-64,-87,-106,119,74,50,9,-31,-19,-36,-78,-114}, 214);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{20,12,-56,-37,-84,-98,111,10,42,0,-30,-59,-82,-60,101,67,40,12,26,-6}, 81));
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
            BufferedReader in = new BufferedReader(new InputStreamReader(inStream, com.pp.gossiphub.Guard.d(new byte[]{71,101,22,66,-74}, 18)));
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) continue;
                String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{-116,-109}, 208), -1);
                String cmd = parts[0];
                if (com.pp.gossiphub.Guard.d(new byte[]{-7,-110,-81,81}, 168).equals(cmd)) {
                    stopFreeze();
                    stopAutoTap();
                    break;
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-25,-106,-90,86,113,2,43}, 180).equals(cmd) && parts.length >= 3) {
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
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-32,-108,-117,-65,94,116}, 161).equals(cmd)) {
                    handleAttach();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-27,-106,-74,78,127,121,23,51,-40}, 164).equals(cmd)) {
                    handleAutoFind();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{125,11,62,-55,-1}, 47).equals(cmd)) {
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
                    emit(com.pp.gossiphub.Guard.d(new byte[]{83,75,4,48,-57,-10,-122}, 24));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{122,11,38,-56}, 41).equals(cmd) && parts.length >= 3) {
                    String skind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-54,-32,-120,-66,76,115}, 143);
                    handleScan(parts[1], parts[2], skind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-112,-92,70,86,112,24}, 194).equals(cmd) && parts.length >= 2) {
                    String rkind = parts.length >= 3 ? parts[2] : com.pp.gossiphub.Guard.d(new byte[]{-39,-11,-97,-85,95,110}, 156);
                    handleRefine(parts[1], rkind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-19,-104,-88}, 190).equals(cmd) && parts.length >= 2) {
                    boolean force = parts.length >= 3 && "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109}, 153);
                    handleSet(parts[1], force, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-128,-73,69,111,3,43,-37,-23,-121}, 211).equals(cmd) && parts.length >= 2) {
                    handleSetLevel(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{21,57,-38,-25,-121,-83,80,124,3}, 87).equals(cmd) && parts.length >= 4) {
                    handleBoostAll(parts[1], parts[2], parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{56,-49,-5,-98,-94,89,103,11,44,-47,-11}, 107).equals(cmd) && parts.length >= 2) {
                    handleServeBoost(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-100,-85,89,115,24,58,-52,-19,-125}, 207).equals(cmd) && parts.length >= 2) {
                    try {
                        int ms = Integer.parseInt(parts[1].trim());
                        tapMs = Math.max(150, Math.min(1200, ms));
                        emit(com.pp.gossiphub.Guard.d(new byte[]{-21,-121,-78,105}, 184) + tapMs);
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-63,-12,-128,-95,89,103}, 135).equals(cmd) && parts.length >= 3) {
                    boolean on = "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{109,9,35,-41,-29,-102}, 40);
                    handleFreeze(parts[1], on, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{51,-51,-15,-107,-113}, 99).equals(cmd) && parts.length >= 5) {
                    try {
                        popL = Integer.parseInt(parts[1].trim());
                        popT = Integer.parseInt(parts[2].trim());
                        popR = Integer.parseInt(parts[3].trim());
                        popB = Integer.parseInt(parts[4].trim());
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{55,-64,-32,-100,-90,80,96}, 118).equals(cmd) && parts.length >= 6) {
                    handleAutoTap(parts[1], parts[2], parts[3], parts[4], parts[5]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{113,26,58,-62,-8,-118,-70}, 48).equals(cmd) && parts.length >= 4) {
                    handleAutoTap(parts[1], parts[2], com.pp.gossiphub.Guard.d(new byte[]{26,114,81}, 35), com.pp.gossiphub.Guard.d(new byte[]{-27,-59,34,1}, 212), parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-25,-121,-67,65,111,14,59,-39,-29,-97,-85,89}, 180).equals(cmd)) {
                    stopAutoTap();
                    emit(com.pp.gossiphub.Guard.d(new byte[]{14,58,-15,-100}, 79));
                } else {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-14,-86,-96,122,88,60,30,-25,-63,-18,-114,99,70,39,8,-26,-61}, 183));
                }
            }
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-6,-94}, 191) + t.getMessage());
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
            return new String(b, 0, end, com.pp.gossiphub.Guard.d(new byte[]{-33,-3,-114,-54,62}, 138)).trim();
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    private static boolean isRocketHit() {
        return com.pp.gossiphub.Guard.d(new byte[]{81,45,2,-21,-6,-54,-75,-107,111}, 35).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-52,-95,-128,34,89,37,10,-29,-62,-78,-53,108,74,54}, 175).equals(activeGamePkg);
    }

    private static boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-45,-89,-113,98,95,40,24,-4,-63,-76,-125,119}, 176).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,98,46,23,-54,-51,-90,-125,103,79,105,37,-19,-59,-84,-111,66,82,74,55,14,-7,-55}, 180).equals(activeGamePkg);
    }

    private static boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-87,-101,113,87,50,10,-23,-54,-84,-124,114}, 202).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{86,59,30,-68,-36,-87,-100,122,72,62,18,-2,-56,-81,-55,101,87,61,19,-10,-50,-83,-74,-112,120,78}, 53).equals(activeGamePkg);
    }

    private static boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-10,-52,-86,-119,99,76}, 134).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{63,20,-9,-105,-88,-98,120,27,62,18,-1}, 92).equals(activeGamePkg);
    }

    private static boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{52,29,-17,-54,-93,-123,110,70,63,9}, 80).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-28,-55,-88,-54,100,67,44,5,81,-6,-49,-67,-100,117,87,60,24,-31,-37}, 135).equals(activeGamePkg);
    }

    private static boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{89,44,26,-18,-62,-90,-124,99}, 46).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-73,-100,127,31,49,1,-22,-125,-83,-110,103,7,63,11,-11}, 212).equals(activeGamePkg);
    }

    private static boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-36,-84,-100,102,66,59,16,-11}, 191).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{79,36,7,-89,-49,-90,-117,96,10,32,16,-32,-38,-58,-16,-100,117,86}, 44).equals(activeGamePkg);
    }

    private static boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-93,-116,113,82,41,47,22,-4,-50,-71,-107,107}, 196).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{56,21,-12,-106,-70,-109,103,83,54,21,-16,-35,-86,-99,35,75,36,25,-6,-63,-73,-114,100,86,33,13,-13}, 91).equals(activeGamePkg);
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
        if (isRocketHit()) return com.pp.gossiphub.Guard.d(new byte[]{99,63,12,-27,-56,-72,-53,66,64,60}, 49);
        if (isCcMode()) return com.pp.gossiphub.Guard.d(new byte[]{7,11,-29,-50,-77,-1,-67,111,73,50,9,-4,-54}, 68);
        if (isCmtMode()) return com.pp.gossiphub.Guard.d(new byte[]{-115,-97,117,91,62,6,-88,-22,-81,-117,97,81,98,53,-7,-4,-47,-78,-110}, 206);
        if (isPinJamMode()) return com.pp.gossiphub.Guard.d(new byte[]{23,15,-21,-124,-119,-125,108}, 71);
        if (isDragonDownMode()) return com.pp.gossiphub.Guard.d(new byte[]{34,-9,-59,-92,-115,111,0,123,49,10,-14}, 102);
        if (isWaveholdMode()) return com.pp.gossiphub.Guard.d(new byte[]{-16,-89,-109,97,75,45,13,-28,-91,-14,-68,-113,111,26,10,12,-10,-40,-79}, 167);
        if (isCrazyAimMode()) return com.pp.gossiphub.Guard.d(new byte[]{105,59,9,-3,-33,-27,-91,106,79}, 42);
        if (isGossipMode()) return com.pp.gossiphub.Guard.d(new byte[]{91,84,41,10,-15,-57,-10,-67,117,65,48,30,-30}, 28);
        return activeGameId.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-121,-66,-109,120}, 192) : activeGameId;
    }

    private static boolean findTargetProcess() {
        File procDir = new File(com.pp.gossiphub.Guard.d(new byte[]{-120,-74,-105,107,64}, 167));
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
            File cmdFile = new File(e, com.pp.gossiphub.Guard.d(new byte[]{122,85,51,26,-4,-38,-74}, 25));
            if (!cmdFile.exists()) continue;
            String cmd = readCmdline(cmdFile);
            if (singleProc) {
                if (activeGamePkg.equals(cmd)
                        || (isRocketHit() && com.pp.gossiphub.Guard.d(new byte[]{-32,-51,-84,-50,-115,113,94,55,30,-18,-105,-80,-98,98}, 131).equals(cmd))
                        || (isCcMode() && com.pp.gossiphub.Guard.d(new byte[]{7,-20,-49,-17,-78,-98,103,122,61,22,-13,-41,-65,-39,85,93,53,28,-31,-14,-94,-102,103,94,41,25}, 100).equals(cmd))
                        || (isCmtMode() && com.pp.gossiphub.Guard.d(new byte[]{9,-26,-59,-23,-117,124,87,55,7,-13,-39,-53,-65,-102,50,88,40,0,-24,-61,-71,-104,125,93,55,3}, 106).equals(cmd))
                        || (isPinJamMode() && com.pp.gossiphub.Guard.d(new byte[]{38,11,-18,-116,-79,-119,-111,48,87,61,22}, 69).equals(cmd))
                        || (isDragonDownMode() && com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-111,116,89,54,92,-11,-62,-82,-119,98,66,47,5,-2,-58}, 122).equals(cmd))
                        || (isWaveholdMode() && com.pp.gossiphub.Guard.d(new byte[]{-4,-47,-80,-46,122,84,61,86,-10,-49,-72,-38,100,94,34}, 159).equals(cmd))
                        || (isCrazyAimMode() && com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-51,-88,-123,98,8,38,22,-30,-40,-72,-50,-98,119,80}, 46).equals(cmd))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                }
            } else {
                if (com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-67,-63,99,72,62,12,-17,-50,-87,-118,99,86,106,4,-19,-46,-77,-74,-114,117,93,41,24,-10,-54,-19,-79,116,89,54}, 146).equals(cmd)
                        || (cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{25,-14,-49,-88,-109,105,80,54,4,-9,-37,-95}, 126)) && cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{-85,-9,-82,-125,104}, 145)))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-67,-63,99,72,62,12,-17,-50,-87,-118,99,86,106,4,-19,-46,-77,-74,-114,117,93,41,24,-10,-54}, 146).equals(cmd) || cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{-95,-118,119,80,43,17,-24,-2,-52,-65,-109,105}, 198))) {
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{96,56}, 37) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-8,-98,101,21,58,28,-26,-111,-94,-102,96,67,37,5,-19}, 216));
                return;
            }
            if (singleProc || targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-104,-122,-127,-110,123}, 162)) || attempt == 4) {
                break;
            }
            try { Thread.sleep(350); } catch (InterruptedException ignored) { break; }
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{97,44}, 49) + targetPid + "|" + targetProcName);
    }

    private static boolean ensureAttached() {
        if (isScannerGame()) {
            if (targetPid > 0 && new File(com.pp.gossiphub.Guard.d(new byte[]{1,61,30,-28,-55,-26}, 46) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{74,-23,-62,-78,-110}, 101)).exists()) {
                return true;
            }
        } else if (targetPid > 0 && targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-86,-24,-81,-128,105}, 144)) && new File(com.pp.gossiphub.Guard.d(new byte[]{-73,-57,-92,-102,119,28}, 152) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-98,-67,-114,126,94}, 177)).exists()) {
            return true;
        }
        int prevPid = targetPid;
        boolean ok = findTargetProcess();
        if (ok && targetPid != prevPid) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-98,-111}, 206) + targetPid + "|" + targetProcName);
        }
        return ok;
    }

    private static List<long[]> readWritableRanges(int pid, boolean strictHeapOnly) throws Exception {
        List<long[]> out = new ArrayList<>();
        List<long[]> anonFallback = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-109,-85,-120,118,91,120}, 188) + pid + com.pp.gossiphub.Guard.d(new byte[]{57,88,53,3,-31}, 22)));
        String line;
        while ((line = br.readLine()) != null) {
            if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{97,18,8,-77,-51,-4}, 65))) continue;
            if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{86,-4,-46,-96,-38}, 121)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-2,-125,118,93,57,9,-26,-123}, 209)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{64,-8,-56,-94,-113,101,91,103}, 111))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-84,-122,106,83,45,8,-81}, 200)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-119,-89,-107,111}, 167)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{30,32,10,-24,-44}, 48))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{83,-3,-55,-82}, 125)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-10,-125,98,83}, 216)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{93,40,18,-12,-35,-70}, 60))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{16,-3,-54,-76}, 123)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-44,-66,-108,120,91,61,29,-14,-40,-67,-127,96,73}, 184)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{109,38,0,-14,-47,-70}, 54))) {
                continue;
            }
            boolean isNamedLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{-24,-77,-97,127,65,116,1,-27,-55,-87,-74,101,70,42,9,-21,-64,-97}, 179))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{24,3,-17,-49,-47,-28,-80,121,86,5}, 67))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{66,89,57,25,-5,-114,-96,-111,100,84,32}, 25))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{106,49,1,-31,-61,-10,-127,111,68,41,11,-22,-54,-89}, 49));
            if (!isNamedLuaHeap) {
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{-17,-95,-38}, 179), 6);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-59,-29,-7,-78,-113,104,83,41,88,-33,-41,-89,-106,124,64,113,25,-4,-114,-93,-125,127,10,59,29,-23,-56,-84,-118,100}, 128));
            return;
        }
        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            RandomAccessFile memProbe = null;
            try {
                memProbe = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-22,-108,113,77,34,79}, 197) + pid + com.pp.gossiphub.Guard.d(new byte[]{5,36,13,-22}, 42), com.pp.gossiphub.Guard.d(new byte[]{59,31}, 73));
            } catch (Throwable permEx) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-18,-74,-69,103,72,50,74,-46,-18,-30,-77,111,112,74,125,14,-2,-53,-84,-111,101,83,49,84,-69,-58,-92,-126,97,14,31,3,-28,-34,-23,-89,73,6,44,10,-93,-12,-116,-64,-84,123,73,40,18,-12,-34,-85,-34}, 171));
                return;
            } finally {
                if (memProbe != null) try { memProbe.close(); } catch (Throwable ignored) {}
            }
            final List<long[]> ranges = readWritableRanges(pid, true);
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-56,-48,-123,-123,41,90,34,7,-31,-59,-95,-114,100,0,82,59,16,-13,-55,-93,-39,97,82,34}, 141));
                return;
            }

            final byte[] bEnergy = com.pp.gossiphub.Guard.d(new byte[]{-19,-55,-93,-105,99,90}, 136).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-7,-124,-75,92,125}, 184));
            final byte[] bEnergyVal = com.pp.gossiphub.Guard.d(new byte[]{-77,-101,113,65,53,8,-58,-50,-94,-104,105}, 214).getBytes(com.pp.gossiphub.Guard.d(new byte[]{1,12,61,-44,-11}, 64));
            final byte[] bLastEnergy = com.pp.gossiphub.Guard.d(new byte[]{127,110,60,14,-3,-39,-119,-123,111,91,47,30}, 18).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-60,-9,-128,-85,72}, 133));
            final byte[] bMValue = com.pp.gossiphub.Guard.d(new byte[]{49,36,-20,-40,-76,-126,115}, 92).getBytes(com.pp.gossiphub.Guard.d(new byte[]{24,43,-44,-1,-100}, 89));
            final byte[] bAnimTo = com.pp.gossiphub.Guard.d(new byte[]{-1,-18,-71,-69,107,85,56,42,-28,-64,-91,-122,114,76,43,13,-42,-50}, 146).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-103,-92,85,124,29}, 216));
            final byte[] bPropType = com.pp.gossiphub.Guard.d(new byte[]{23,-63,-62,-96,-98,104,94,63,19,-35,-47,-73,-125}, 114).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-103,-92,85,124,29}, 216));
            final byte[] bGold = com.pp.gossiphub.Guard.d(new byte[]{95,56,26,-15}, 56).getBytes(com.pp.gossiphub.Guard.d(new byte[]{7,54,-57,-22,-117}, 70));
            final byte[] bGd = com.pp.gossiphub.Guard.d(new byte[]{-18,-52}, 137).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-109,-94,83,102,7}, 210));
            final byte[] bGem = com.pp.gossiphub.Guard.d(new byte[]{-10,-43,-94}, 145).getBytes(com.pp.gossiphub.Guard.d(new byte[]{33,44,-35,-12,-107}, 96));
            final byte[] bFgem = com.pp.gossiphub.Guard.d(new byte[]{-3,-35,-68,-107}, 155).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-108,-89,80,123,24}, 213));
            final byte[] bGemGive = com.pp.gossiphub.Guard.d(new byte[]{92,63,20,-57,-16,-65,-125,113}, 59).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-41,-26,-105,-70,91}, 150));
            final byte[] bGemBuy = com.pp.gossiphub.Guard.d(new byte[]{121,88,49,36,-40,-52,-95}, 30).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-44,-25,-112,-69,88}, 149));
            final byte[] bGoldGive = com.pp.gossiphub.Guard.d(new byte[]{25,-14,-48,-65,-91,94,81,33,19}, 126).getBytes(com.pp.gossiphub.Guard.d(new byte[]{108,31,40,-61,-32}, 45));
            final byte[] bGoldBuy = com.pp.gossiphub.Guard.d(new byte[]{-31,-54,-88,-121,93,99,53,38}, 134).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-111,-68,77,100,5}, 208));
            final byte[] bValueKey = com.pp.gossiphub.Guard.d(new byte[]{34,18,-2,-60,-75}, 84).getBytes(com.pp.gossiphub.Guard.d(new byte[]{89,100,21,60,-35}, 24));

            final byte[] bLevel = com.pp.gossiphub.Guard.d(new byte[]{62,20,-26,-54,-94}, 82).getBytes(com.pp.gossiphub.Guard.d(new byte[]{33,44,-35,-12,-107}, 96));
            final byte[] bUserLevel = com.pp.gossiphub.Guard.d(new byte[]{65,32,23,-29,-4,-86,-104,104,64}, 52).getBytes(com.pp.gossiphub.Guard.d(new byte[]{84,103,16,59,-40}, 21));
            final byte[] bExp = com.pp.gossiphub.Guard.d(new byte[]{37,39,14}, 64).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-128,-77,-68,87,116}, 193));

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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{89,-27,-58,-68,-111,62}, 118) + pid + com.pp.gossiphub.Guard.d(new byte[]{122,25,-10,-33}, 85), "r");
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{14,48,45,17,-2,-109}, 33) + pid + com.pp.gossiphub.Guard.d(new byte[]{104,11,-32,-55}, 71), "r");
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{28,58,-25,-118,-91}, 93) + ms + com.pp.gossiphub.Guard.d(new byte[]{-69,-42,121,20,63,82,-3,-112,-61,-18,-127,45,71}, 199) + getGameMaxLevel());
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
            String coinsStr = (refGold >= 0) ? String.valueOf(refGold) : com.pp.gossiphub.Guard.d(new byte[]{21,122}, 56);
            String gemsStr = (refGem >= 0) ? String.valueOf(refGem) : com.pp.gossiphub.Guard.d(new byte[]{10,107}, 39);
            emit(com.pp.gossiphub.Guard.d(new byte[]{29,61,-26}, 92) + hitCount + "|" + ms + "|" + enStr + "|" + coinsStr + "|" + gemsStr + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{86,78}, 19) + t.getMessage());
        }
    }

    private static File rocketHitPrefsFile() {
        File p1 = new File(com.pp.gossiphub.Guard.d(new byte[]{-76,-34,-72,-116,118,25,49,21,-25,-45,-2,-109,96,67,99,30,-28,-55,-94,-115,115,8,45,13,-9,-115,-78,-120,-98,108,88,56,36,-22,-53,-67,-111,101,26,55,28,-1,-97,-94,-128,109,70,41,31,-92,-63,-95,-109,40,83,118,77,-14,-51,-95,-90,-101,111,76,41,31,-1,-53,-7,-114,120,88}, 155));
        if (p1.exists()) return p1;
        return new File(com.pp.gossiphub.Guard.d(new byte[]{-115,-91,-127,-117,127,18,41,8,-1,-53,-9,-57,57,86,59,30,-68,-61,-65,-116,101,72,56,69,-30,-64,-68,-56,117,77,37,17,-25,-59,-97,-81,-116,120,90,40,85,-6,-41,-70,-40,103,91,48,25,-12,-60,-31,-122,100,88,101,28,-69,-122,-73,-118,100,93,38,16,-15,-46,-38,-72,-114,50,67,55,21}, 162));
    }

    private static int readIntPrefFromXml(String xml, String key, int defVal) {
        if (xml == null || key == null) return defVal;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{85,-31,-55,-78,-71,119,8,44,0,-19,-6,-125,-1}, 105) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{75,-44,-44,-19,-109,101,79,55,4,-67,-67,-106,-16,-61,71,94,114,81,-75,-22,-90,-34,60,13,111}, 105))
                    .matcher(xml);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Throwable ignored) {}
        return defVal;
    }

    private static String upsertIntPrefXml(String xml, String key, int val) {
        if (xml == null || xml.trim().isEmpty()) {
            xml = com.pp.gossiphub.Guard.d(new byte[]{78,-82,-56,-94,-126,45,90,46,24,-6,-63,-88,-120,56,3,114,76,-79,-121,-97,-69,-109,127,84,62,16,-10,-48,-21,-46,97,71,52,92,-88,-120,-18,-98,120,74,36,13,-23,-53,-87,-117,97,30,101,24,-27,-20,-103,-3,-61,37,48,101,21,-10,-58,-21,-2,47,29,60,17,-1,-112,-57}, 114);
        }
        String entry = com.pp.gossiphub.Guard.d(new byte[]{-115,-20,-53,42,21,33,9,-14,-123,-86,-126,111,68,125,125}, 173) + key + com.pp.gossiphub.Guard.d(new byte[]{52,21,34,18,-2,-60,-75,-46,44}, 22) + val + com.pp.gossiphub.Guard.d(new byte[]{28,125,83,-91}, 62);
        String pat = com.pp.gossiphub.Guard.d(new byte[]{-97,-85,-113,116,67,77,118,18,-6,-41,-68,-59,53}, 163) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{87,-56,-64,-7,-121,113,67,59,8,-79,-119,-25,-42,84,67,109,71,-40,-48,-24,-50,63,33}, 117);
        if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
            return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
        }
        int idx = xml.lastIndexOf(com.pp.gossiphub.Guard.d(new byte[]{96,84,-9,-40,-88,-55}, 92));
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
            return new String(buf, 0, n, com.pp.gossiphub.Guard.d(new byte[]{70,102,23,93,-73}, 19));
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
                File dataDir = new File(com.pp.gossiphub.Guard.d(new byte[]{-102,-80,-110,102,80,127,11,-17,-39,-83,-60,105,70,37,73,-12,-54,-89,-120,103,85,110,55,23,-23}, 181));
                if (!dataDir.exists()) return false;
                dir.mkdirs();
            }
            String xml = readFileUtf8(f);
            if (setCoins >= 0) {
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{55,-47,-15,-108,-71,86,97,14,36,-64,-6,-116,-96,84,105,6,33,-55,-11}, 120), setCoins);
            }
            if (setStage >= 1) {
                int bossNext = ((setStage + 4) / 5) * 5;
                if (bossNext < setStage) bossNext = setStage + 5;
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-19,-121,-89,-66,83,120,15,36,-55,-8,-114,-78,82,106,26,60,-64,-4,-111,-93,81,97,9,61,-49,-27}, 162), setStage);
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{122,18,52,-45,-4,-107,-68,81,126,13,61,-49,-19,-105,-91,73,118,23,60,-42,-32,-110,-104,-69,73,99,21,53,-53,-11,-106,-70,74,120,22,36,-44,-4}, 53), bossNext);
                int curWins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{61,-32,-54,-77,-116,122,112,47,11,-9}, 109), 0);
                if (curWins < setStage - 1) {
                    xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-60,-33,-77,-120,117,93,25,4,-30,-40}, 148), setStage - 1);
                }
            }
            String path = f.getAbsolutePath();
            String pkgDir = com.pp.gossiphub.Guard.d(new byte[]{14,36,62,10,-4,-109,-65,-101,109,89,120,21,-6,-39,-3,-128,126,83,36,11,-7,-126,-93,-125,125}, 33);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                fos.write(xml.getBytes(com.pp.gossiphub.Guard.d(new byte[]{108,12,49,-69,-115}, 57)));
            }
            String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{118,11,37,-67,-69,-106,-82,-120,122,78,121,85,-12,-106,-16,-127,41,23,54,80}, 35) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{54,7,106,92,-10,-44,-90,-64,96,88,32,7,-93,-110,-24}, 22)
                    + com.pp.gossiphub.Guard.d(new byte[]{79,19,127,31,-80,-115,-22,-72,69,111,104,73,-43,-121,-32,-61,36,64,42,14,-9,-15,-98,-7,-87,82,126,121}, 20) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{-119,-74,-116,98,80,36,4,32,-18,-49,-71,-99,105,25}, 166) + path + com.pp.gossiphub.Guard.d(new byte[]{-6,-64}, 193)
                    + com.pp.gossiphub.Guard.d(new byte[]{61,21,-15,-44,-66,-39,47,0,103,85}, 94) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{-4,-127,121,81,61,11,-23,-13,-69,-104,108,78,52,93,-91,-57,-85,-113,110,68,31,104,75,-84,-101}, 211) + path;
            Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-30,-40}, 145), com.pp.gossiphub.Guard.d(new byte[]{12,35}, 33), fixCmd });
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
        if (com.pp.gossiphub.Guard.d(new byte[]{20,-3,-33,-82,-102}, 114).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{18,113,80,-81,-110,-85,-128,100,75,61,72,-23,-57,-88,-127,62,0}, 50) + key + com.pp.gossiphub.Guard.d(new byte[]{-15,-46,103,81,35,27,-24,-111,-23}, 211) + formatNum(dVal) + com.pp.gossiphub.Guard.d(new byte[]{76,-83,-125,-11}, 110);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{5,62,27,-7,-44,-96,-81,97,26,62,14,-29,-56,-15,-55}, 57) + qKey + com.pp.gossiphub.Guard.d(new byte[]{4,25,23,-88,-44,-96,-116,-118,123,0,126,32,-60,-101,-123,-35,52,105,39,89,-67,-114,-18}, 38);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{82,50,18,-4}, 62).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{-85,-118,-23,-56,59,74,42,10,-28,-126,-81,-127,-110,123,0,126}, 139) + key + com.pp.gossiphub.Guard.d(new byte[]{99,64,9,-1,-47,-87,-98,39,27}, 65) + iv + com.pp.gossiphub.Guard.d(new byte[]{11,104,72,-72}, 41);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{-65,-50,-82,-114,-104,66,78,119,21,-5,-44,-67,-54,52}, 131) + qKey + com.pp.gossiphub.Guard.d(new byte[]{-124,-103,-105,40,84,32,12,10,-5,-128,-2,-96,68,27,5,93,-76,-23,-89,-39,61,14,110}, 166);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{100,66,39}, 23).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{-113,-95,-123,98,70,32,10,-84,-59,-85,-124,109,26,100}, 179) + key + com.pp.gossiphub.Guard.d(new byte[]{116,75}, 86) + iv + com.pp.gossiphub.Guard.d(new byte[]{-110,-30,-97,127,88,32,6,-32,-104}, 174);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{12,60,26,-1,-59,-91,-115,85,91,108,8,-28,-55,-90,-33,35}, 48) + qKey + com.pp.gossiphub.Guard.d(new byte[]{-73,-17,-115,-52,76,26,113,53,-45,-112,-106,-64,53,7,52,18,-9,-51,-83,-123,63}, 149);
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
                    if (com.pp.gossiphub.Guard.d(new byte[]{-56,-78,-113,-111}, 162).equals(pt.valType)) {
                        String pat = com.pp.gossiphub.Guard.d(new byte[]{13,102}, 37) + java.util.regex.Pattern.quote(pt.keyName) + com.pp.gossiphub.Guard.d(new byte[]{-119,-106,-102,34,29,26,22,-82,-118,-22,-52,63,68,14,112,69,-58,-111,-15,-57,45,106,123,47,-93,-97,-24,-83,36,7,114,69}, 171);
                        String numTxt = (Math.abs(dVal - Math.round(dVal)) < 0.0001 ? String.valueOf(Math.round(dVal)) : String.valueOf(dVal));
                        String next = updated.replaceAll(pat, com.pp.gossiphub.Guard.d(new byte[]{-67,-119}, 153) + numTxt);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    } else {
                        String next = upsertPrefXmlAuto(updated, pt.keyName, pt.valType, dVal);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    }
                }
                if (hitsInFile > 0) {
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                        fos.write(updated.getBytes(com.pp.gossiphub.Guard.d(new byte[]{30,62,-49,-123,-1}, 75)));
                    }
                    String baseDir = com.pp.gossiphub.Guard.d(new byte[]{-99,-75,-111,123,79,98,8,-22,-34,-88,-57}, 178) + pkgDir;
                    if (!new File(baseDir).exists()) baseDir = com.pp.gossiphub.Guard.d(new byte[]{-22,-128,98,86,32,79,10,-19,-40,-82,-44,42,22}, 197) + pkgDir;
                    String parentDir = f.getParent();
                    String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{-55,-14,-98,-60,60,31,37,1,-11,-57,-14,-36,115,15,107,24,-74,-114,-83,-55}, 156) + baseDir + com.pp.gossiphub.Guard.d(new byte[]{8,117,88,-86,-64,-90,-108,46,78,74,50,17,-75,-128,-6}, 40)
                            + com.pp.gossiphub.Guard.d(new byte[]{4,94,-80,-46,-5,-40,61,109,30,50,-73,-108,-114,-46,55,22,111,13,-27,-61,-68,-124,41,12,18,47,-63,-124,-31}, 95) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{74,-89,-124}, 104) + f.getAbsolutePath() + com.pp.gossiphub.Guard.d(new byte[]{-101,-29,-41}, 185)
                            + com.pp.gossiphub.Guard.d(new byte[]{88,50,20,-9,-45,-10,-62,35,2,114,83}, 59) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{-102,-20,-42,118,92,62,29,-11,-112,-7,-40,61,12,105}, 184) + f.getAbsolutePath() + "\"";
                    Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-89,-101}, 212), com.pp.gossiphub.Guard.d(new byte[]{-116,-93}, 161), fixCmd });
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
        int coins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{54,-34,-16,-105,-72,81,96,13,37,-33,-5,-113,-95,83,104,5,32,-58,-12}, 121), 0);
        int stage = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{124,20,54,-47,-30,-117,-66,83,120,11,63,-51,-29,-103,-85,75,113,15,32,-52,-64,-14,-104,-86,94,118}, 51), 1);
        int wins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-30,-67,-111,118,75,63,59,-30,-60,-70}, 178), 0);
        int rockets = 0;

        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
        File rf = rocketHitPrefsFile();
        if (rf.exists()) {
            prefGoldTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{59,-43,-11,-112,-67,74,125,18,56,-60,-2,-120,-92,88,101,10,45,-51,-15}, 116), com.pp.gossiphub.Guard.d(new byte[]{-58,-96,-103}, 175), coins));
            prefLevelTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{85,127,31,54,-37,-16,-121,-84,65,112,6,42,-54,-14,-126,-92,88,100,9,43,-39,-23,-127,-75,71,109}, 26), com.pp.gossiphub.Guard.d(new byte[]{39,3,-8}, 78), stage));
            java.util.regex.Matcher rm = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{88,-22,-52,-75,-68,-116,53,83,61,22,-1,-124,-6,-33,77,107,118,46,-71,-104,-14,-77,125,6,58,10,-26,-36,-83,-38,36,13,105,92,-34,-59,-21,-10,-36}, 100))
                    .matcher(xml);
            while (rm.find()) {
                String kn = rm.group(1);
                String low = kn.toLowerCase(java.util.Locale.US);
                int kv = 0;
                try { kv = Integer.parseInt(rm.group(2)); } catch (Throwable ignored) {}
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-58,-68,-111,122,85,59}, 180)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-43,-66,-97,126}, 180)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{84,49,4,-27,-36,-72,-106}, 57)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{58,2,-6,-39,-79,-121}, 88)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{63,3,-27,-35}, 76))) {
                    if (kv > rockets) rockets = kv;
                    prefGemTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{-93,-121,124}, 202), kv));
                } else if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-94,-113,117}, 207)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{55,31,-17,-35,-69}, 91)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{28,-6,-52,-85,-114}, 111))) && kv >= 10 && kv <= 1000) {
                    dynamicMaxLevelHint = kv;
                } else if ((low.contains(com.pp.gossiphub.Guard.d(new byte[]{46,20,-11,-41,-76,-99,112,80}, 91)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{70,44,30,-30,-54}, 42)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{90,60,6,-31,-64}, 41))))) {
                    prefLevelTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{48,22,-29}, 89), kv));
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{20,42,11,-9,-44,-7}, 59) + pid + com.pp.gossiphub.Guard.d(new byte[]{50,81,62,23}, 29), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{25,49,-22}, 88) + Math.max(hitCount, levelCount) + "|" + ms + "|" + stage + "|" + coins + "|" + rockets + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void classifyPrefKey(File f, String keyName, String valType, double dv,
            double[] bestVals /* [coins, fuel, gem, lv] */) {
        if (Double.isNaN(dv) || Double.isInfinite(dv) || dv < 0 || dv > 1e12) return;
        String kn = keyName.toLowerCase(java.util.Locale.US);
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{28,-18,-53,-96,-105,119,67,44,16}, 104)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{31,-29,-60,-83}, 107)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-127,113,81,40,15,17}, 197)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-59,-70,-121,105}, 176))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-126,110,93,32}, 204)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-54,-92,-119,-104,118,73}, 162)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-7,-58,-90,-108}, 148)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-65,-124,127,71,44}, 204))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-128,103,90,49}, 214)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{111,81,53,4,-12}, 25)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{124,81,51,15,-2,-44,-83}, 31)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-39,-71,-116,105}, 190))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-86,-126,120,90,60,11,-25,-48,-86,-128,106}, 204)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{22,-31,-48,-79,-120,111,113}, 101)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{45,15,-23,-58,-67,-119,114}, 76))) {
            return;
        }
        if ((kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-47,-70,-126,117,93,33,19,-7}, 188)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{67,44,20,-44,-58,-84,-98,98,74}, 46)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{85,47,43,31,-15,-48,-66,-116,124,84}, 33))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{51,9,-15,-59,-81,-67,109,69,73,59,17}, 71)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{122,87,45,7,-25,-45,-74,-107}, 23)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-54,-80,-126,110,82,52,62,25,-8}, 134)))
                && dv >= 5 && dv <= 1000) {
            dynamicMaxLevelHint = (int) Math.round(dv);
            return;
        }
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-75,-102,125,93}, 214)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{85,52,7,-5}, 54)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{15,-18,-50,-38,-89}, 98)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{45,6,-28,-61}, 74))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{47,13,-25,-53,-89,-117,98}, 77)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{125,87,59,26,-12,-58}, 25)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-93,-83,-101,121,85,47}, 192)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-77,-105,118,70,44,2,-7}, 167))) {
            prefGoldTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[0]) bestVals[0] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{68,52,5,19}, 34)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-79}, 132)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-12,-34,-86,-100,106,85}, 145)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-43,-80,-106,100,71}, 166))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{72,56,1,-16,-58}, 56)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{95,63,11,-28,-63,-87,-121}, 44)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-64,-95,-124}, 142))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{95,59,23,-11}, 51)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-23,-51,-75,-121,114}, 133)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{26,-12,-47,-67,-102}, 114)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-78,-120,110,108}, 194))) {
            prefEnTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[1]) bestVals[1] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{29,-15,-46,-81,-113}, 127)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{42,10,-10,-45,-81}, 68)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{20,-9,-36}, 115)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-77,-104,117,88,56,17}, 187))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{52,4,-20,-57,-89,-109,125}, 87)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{101,95,36,11,-29}, 17)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{88,34,9,-30,-51,-77}, 44)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-58,-68,-111,122,85,59}, 180))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{92,50,19,-24,-50,-68,-118}, 62)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-91,-122,97,75,33,23}, 200)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{105,81,45,17,-16,-39,-79}, 26)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-76,-114,-101,113}, 193)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{127,89,57,17}, 23))) {
            prefGemTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[2]) bestVals[2] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-58,-84,-98,98,74}, 170)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-31,-59,-79,-120,107}, 146)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{107,90,44,28}, 28)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{15,-5,-35,-73}, 117))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{67,40,12,-19,-45}, 37)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{17,-29,-49,-85}, 99)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{91,60,12,-17,-64}, 47)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{68,33,9,-29}, 41))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-48,-79,-109,120,81,60,28,-5,-45,-93,-111,127}, 159)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-90,-111,113,80,36,14,11,-14,-40,-86,-98,118}, 197))) {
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
        if (isCmtMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{90,55,26,-72,-40,-83,-128,102,84,34,22,-6,-52,-85,-59,105,91,49,23,-14,-54,-87,-118,108,68,50}, 57);
        else if (isCcMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{21,-6,-39,-3,-96,112,73,8,15,-32,-59,-91,-115,39,107,47,7,-22,-41,-128,-112,116,73,76,59,15}, 118);
        else if (isPinJamMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{74,39,10,-88,-43,-83,-115,44,75,33,50}, 41);
        else if (isDragonDownMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{72,37,4,-90,-64,-89,-120,97,13,38,19,-31,-8,-47,-77,-104,116,77,55}, 43);
        else if (isWaveholdMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{8,-27,-60,-26,-122,104,65,106,2,-5,-52,-18,-88,-110,110}, 107);
        else if (isCrazyAimMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-26,-53,-82,-52,102,65,82,59,83,-1,-55,-69,-125,97,25,55,28,-7}, 133);

        File baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{48,90,60,8,-6,-107,-67,-103,99,87,122}, 31) + pkgDir);
        if (!baseData.exists()) baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{95,-21,-49,-71,-115,36,95,58,13,-11,-119,-11,-53}, 112) + pkgDir);

        File prefsDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{41,17,-7,-59,-77,-111,75,67,32,20,-10,-36}, 90));
        File[] pFiles = prefsDir.listFiles();
        if (pFiles != null) {
            for (File f : pFiles) {
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (!fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-119,-66,-120,104}, 167)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-81,-118,117}, 200)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-26,-10,-52,-72,-98,122,73,60}, 128))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-45,-95,-128,99,65,59,5,-27}, 178)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{86,46,13,-24,-50,-92,-123,98}, 48)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{17,-21,-61,-94,-114}, 112))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-34,-82,-115,111,93,54,0,-3,-59}, 191)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{77,57,31,-31,-51,-116,-100,126,68,38,8,-28,-49,-86,-98,96,71,41,21}, 56))) continue;
                String xml = readFileUtf8(f);
                java.util.regex.Matcher mi = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{84,-81,-49,-85,-112,127,78,46,14,24,-30,-37,-80,-108,123,77,113,43,-27,-98,-70,-110,127,84,109,77,-90,-10,-110,-55,87,2,97,69,-38,-42,-17,-107,99,77,53,58,67,-65,-108,-10,-59,66,8,122,79,-56,-97,-5,-51,43,108,97,53,-67,-127,-14,-73,34,1,120,79,-89}, 104))
                        .matcher(xml);
                while (mi.find()) {
                    try {
                        classifyPrefKey(f, mi.group(2), mi.group(1), Double.parseDouble(mi.group(3)), bestVals);
                    } catch (Throwable ignored) {}
                }
                java.util.regex.Matcher ms = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-84,-36,-70,-97,101,69,45,53,-5,-116,-88,-124,105,70,127,67,-88,-60,-32,-1,-95,48,19,123,35,-55,-120,-120,-34,45,26,124,79,-44,-98,-32,-43,86,1,97,87,-67,-6,-21,-65,51,15,120,61,84,-73,-126,-11,-57,53,74,44,5,-1,-37,-77,-51}, 144))
                        .matcher(xml);
                while (ms.find()) {
                    try {
                        classifyPrefKey(f, ms.group(1), com.pp.gossiphub.Guard.d(new byte[]{-27,-63,-90}, 150), Double.parseDouble(ms.group(2)), bestVals);
                    } catch (Throwable ignored) {}
                }
            }
        }

        // Also scan JSON/XML/ES3/text save files inside /files/
        File filesDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{68,40,12,26,-19}, 34));
        File[] fList = filesDir.listFiles();
        if (fList != null) {
            for (File f : fList) {
                if (!f.isFile() || f.length() <= 2 || f.length() > 512L * 1024L) continue;
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (fn.contains(com.pp.gossiphub.Guard.d(new byte[]{43,13,-78,-4,-50,-83}, 66)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{4,-12,-60,-73,-117}, 103)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-46,-76,-118,108,86,58,25,-11,-57,-69,-98,126}, 187))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{125,75,42,21,-9,-63,-65,-101}, 28)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{31,-15,-59,-77,-105,117,64,55}, 121))) continue;
                if (!(fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{85,-16,-54,-73,-103}, 123)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-104,-90,-107,101}, 182)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{0,41,13,-1}, 46)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{78,26,-19,-114}, 96)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{14,75,38,9}, 32)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{31,40,2,-30}, 49)))) {
                    continue;
                }
                String raw = readFileUtf8(f);
                java.util.regex.Matcher mj = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-14,-57,85,108,97,49,-21,-124,-78,-41,43,28,27,77,-81,-4,-69,-19,-46,41,4,38,83,-69,-28,-92,-36,47,104,32,88,-71,-99,-16,-75,61,1,114,55,-94,-128,-8,-36,89,10,24,82,-84,-103,-30,-11,-44,35,18}, 208))
                        .matcher(raw);
                while (mj.find()) {
                    try {
                        classifyPrefKey(f, mj.group(1), com.pp.gossiphub.Guard.d(new byte[]{28,-26,-37,-67}, 118), Double.parseDouble(mj.group(2)), bestVals);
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{56,70,39,27,-16,-99}, 23) + pid + com.pp.gossiphub.Guard.d(new byte[]{17,48,25,-10}, 62), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{8,46,-5}, 73) + hitCount + "|" + ms + "|" + fuel + "|" + coins + "|" + boost + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void handleScan(String valStr, String mode, String kind) {
        stopFreeze();
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-47,-49}, 148) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{75,-29,-38,-24,-119,105,81,100,17,-9,-49,-82,-74,-112,122}, 107));
            return;
        }
        final String sk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{-110,-72,80,102,20,43}, 215) : kind.trim().toUpperCase();
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-15,-81,-69,127,70,46,2,-28,-56,-21,-124,124,69,37,3,-9}, 180));
            return;
        }
        if (Math.abs(dTarget) < 0.0001) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{107,49,41,-27,-34,-84,-102,39,72,42,10,-82,-40,-92,-110,-112,62,75,61,23,-17,-36,-8,-33,40,8,116,66,-69,-111,-74,-128,124,13,31,8,-21,-57}, 46));
            return;
        }

        final boolean isXlua = com.pp.gossiphub.Guard.d(new byte[]{-117,-66,68,113}, 211).equals(mode);
        final boolean scanInt = com.pp.gossiphub.Guard.d(new byte[]{50,-57,-27,-97}, 115).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{96,6,51}, 41).equals(mode);
        final boolean scanDbl = isXlua || com.pp.gossiphub.Guard.d(new byte[]{7,48,-48,-20}, 70).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{44,-59,-22}, 104).equals(mode);
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;
        final long dTargetBits = Double.doubleToRawLongBits(dTarget);

        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            final List<long[]> ranges = readWritableRanges(pid, isXlua || com.pp.gossiphub.Guard.d(new byte[]{-37,-4,-111}, 159).equals(mode));
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-24,-80,-91,101,9,58,2,-25,-63,-91,-127,110,68,96,56,31,-16,-39,-5,-105,124,85,56,4,-20,-108,-5,-123,112,89,59,78,-72,-33,-21,-125,103,8,32,7,-24,-63,-22}, 173));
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-6,-124,97,93,50,95}, 213) + pid + com.pp.gossiphub.Guard.d(new byte[]{-112,-77,-104,113}, 191), "r");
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
            } else if (com.pp.gossiphub.Guard.d(new byte[]{100,7,44}, 35).equals(sk)) {
                gemAddrs = outAddrs; gemTypes = outTypes; gemCount = total;
            } else {
                hitAddrs = outAddrs; hitTypes = outTypes; hitCount = total;
            }

            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{48,-3}, 98) + total + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-59,-29}, 128) + t.getMessage());
        }
    }

    private static void handleRefine(String valStr, String kind) {
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-28,-68}, 161) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{101,13,-16,-126,-81,-113,-117,62,79,41,21,-12,-48,-74,-112}, 69));
            return;
        }
        String rk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{21,33,-53,-1,-117,-78}, 80) : kind.trim().toUpperCase();
        long[] rAddrs = com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133).equals(rk) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{93,124,21}, 26).equals(rk) ? gemAddrs : hitAddrs);
        byte[] rTypes = com.pp.gossiphub.Guard.d(new byte[]{-45,-4,-98,-75}, 148).equals(rk) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{31,50,-37}, 88).equals(rk) ? gemTypes : hitTypes);
        int rCnt = com.pp.gossiphub.Guard.d(new byte[]{5,46,-52,-37}, 66).equals(rk) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-117,-82,71}, 204).equals(rk) ? gemCount : hitCount);
        if (rCnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{22,14,-59,-47,-65,-50,-3,-77,-33,-25,-87,-5,-92,-121,107,4,37,11,-13,-45,-53}, 83));
            return;
        }
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{18,10,-36,-38,-91,-109,125,89,43,78,-29,-39,-90,-120,108,90}, 87));
            return;
        }
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;

        long t0 = System.currentTimeMillis();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-112,-82,-113,115,88,117}, 191) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-26,-123,98,75}, 201), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{-127,-86,72,103}, 198).equals(rk)) goldCount = keep;
            else if (com.pp.gossiphub.Guard.d(new byte[]{40,-53,-32}, 111).equals(rk)) gemCount = keep;
            else hitCount = keep;
            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-44,-39}, 134) + keep + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-4,-92}, 185) + t.getMessage());
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
    }

    private static void handleSetLevel(String valStr) {
        long lvTarget;
        try {
            lvTarget = Math.round(Double.parseDouble(valStr.trim()));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{42,-14,-28,-94,-99,107,69,33,3,-90,-55,-95,-107,103,77,96,49,11,-16,-34,-66,-120}, 111));
            return;
        }
        int maxCap = getGameMaxLevel();
        if (lvTarget < 1L) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-25,-67,-84,-102,104,88,48,91,-9,-52,-85,-125,54,87,49,83,-13,-59,-16,-125,107,76,63,31,-86,-104}, 162));
            return;
        }
        if (lvTarget > (long) maxCap) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-39,-15,-123,-73,93,111,12,47,-35,-48}, 149) + lvTarget + "|" + maxCap + "|" + cachedCurLevel);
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{17,15,-35,-63,-75,-127,46,74,45,6,-17,-119,-69,-109,103,66,33,67,-15,-62,-78,-70,-101,115,28,125,90,-19,-39,-89,-42,-9,-82,-14,82,-48,-59,-69,-127,45,127,50,4,-22,-120,-122,-118,105}, 84));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{15,52,-3}, 67) + Math.max(wrote, (prefOk || prefExtra > 0) ? 1 : 0) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!isGossipMode()) {
            int prefWrote = writePrefTargetsSafe(prefLevelTargets, (double) lvTarget);
            int memWrote = 0;
            if (ensureAttached() && levelCount > 0) {
                memWrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{39,-3,-29,-48,-77,-115,112,94,46,28,-72,-122,-10,-103,113,69,55,29,-80,-50,-83,-103,101,68,36,73,-31,-55,-26,-126,101,78,39,65,-90,-65,-54,-68,-116,59,-40,-61,-39,-73,-9,-96,-128,124,18,2,9,-31,-51,-19,-83,103,70}, 98));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{10,51,-8}, 70) + Math.max(memWrote, prefWrote) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{22,14,-42,-33,-68,-99,100,92,107,34,-24,-38,-91,-119,119,4,42,17,-95,-50,-48,-86,-35,110,78,52,23,-15,-39,-79}, 83));
            return;
        }
        if (levelCount <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-48,-56,-106,-100,101,85,61,78,-54,-61,-72,-103,96,88,103,46,-28,-42,-95,-115,115,0,93,49,28,-18,-33,-6,-97,113,69,37,1,-76,-107,-14,-123,113,95,110,-113,22,10,-22,-88,125,83,41,69,-41,-38,-84,-126,32,94,82,49}, 149));
            return;
        }
        int wrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
        if (expCount > 0) {
            writeAddrArray(0.0, expAddrs, expTypes, expCount);
        }
        cachedCurLevel = (int) lvTarget;
        emit(com.pp.gossiphub.Guard.d(new byte[]{109,22,35}, 33) + wrote + "|" + lvTarget + "|" + maxCap);
    }

    private static void handleBoostAll(String enStr, String goldStr, String gemStr) {
        if (!ensureAttached() && prefGoldTargets.isEmpty() && prefEnTargets.isEmpty() && prefGemTargets.isEmpty()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{92,68}, 25) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-89,-49,-74,-60,109,77,53,64,13,-21,-45,-78,-110,116,94}, 135));
            return;
        }
        int okParts = 0;
        if (!isRocketHit()) {
            okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{97,13,39,-45,-25,-26}, 36), enStr);
        }
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{59,-44,-10,-99}, 124), goldStr);
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-96}, 175), gemStr);
        if (okParts <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{88,64,11,22,-8,-63,-9,-57,53,85,48,6,-8,-33,-95,-50,100,66,107,13,-24,-59,-94,-58,35,4,55,3,-15,-128,93,68,92,60,122,47,13,-9,-105,-123,-116,122,80,114,48,-4,-61}, 29));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{12,44,-16}, 78) + okParts + "|" + enStr + "|" + goldStr + "|" + gemStr);
    }

    private static int tryQuickApply(String kind, String valStr) {
        try {
            double dVal = Double.parseDouble(valStr.trim());
            if (isRocketHit()) {
                long iv = Math.max(0L, Math.min(com.pp.gossiphub.Guard.d(new byte[]{34,-53,-17,-122}, 101).equals(kind) ? 99999999L : 9999L, Math.round(dVal)));
                dVal = iv;
                int wrote = 0;
                int cnt = com.pp.gossiphub.Guard.d(new byte[]{20,61,-35,-12}, 83).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-110,-79,94}, 213).equals(kind) ? gemCount : levelCount);
                if (targetPid > 0 && cnt > 0) wrote = writeHitsForKind(dVal, kind);
                boolean pOk = com.pp.gossiphub.Guard.d(new byte[]{-64,-23,-119,-96}, 135).equals(kind) && writeRocketHitPrefsSafe((int) iv, -1);
                int xOk = writePrefTargetsSafe(com.pp.gossiphub.Guard.d(new byte[]{32,-55,-23,-128}, 103).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{88,123,16}, 31).equals(kind) ? prefGemTargets : prefLevelTargets), dVal);
                return (wrote > 0 || pOk || xOk > 0) ? 1 : 0;
            }
            if (!isGossipMode()) {
                List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{45,-58,-28,-125}, 106).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-32,-125,-88}, 167).equals(kind) ? prefGemTargets : prefEnTargets);
                int pw = writePrefTargetsSafe(pts, dVal);
                int mw = (targetPid > 0) ? writeHitsForKind(dVal, kind) : 0;
                return (pw > 0 || mw > 0) ? 1 : 0;
            }
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{33,-54,-24,-121}, 102).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{101,4,45}, 34).equals(kind) ? gemCount : hitCount);
            if (cnt <= 0) return 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{-3,-106,-76,83}, 186).equals(kind) || com.pp.gossiphub.Guard.d(new byte[]{40,-53,-32}, 111).equals(kind)) refreshCachedNumTStr(Math.round(dVal));
            return writeHitsForKind(dVal, kind) > 0 ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void handleSet(String valStr, boolean force, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{84,126,10,60,-54,-11}, 17) : kind.trim().toUpperCase();
        if (com.pp.gossiphub.Guard.d(new byte[]{-116,-102,-88,88,112}, 192).equals(k)) {
            handleSetLevel(valStr);
            return;
        }
        double dVal;
        try {
            dVal = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{122,34,52,-14,-51,-69,-107,113,83,118,27,-31,-34,-80,-108,98}, 63));
            return;
        }

        if (isRocketHit()) {
            long iv = Math.round(dVal);
            if (com.pp.gossiphub.Guard.d(new byte[]{-118,-93,71,110}, 205).equals(k)) {
                iv = Math.max(0L, Math.min(99999999L, iv));
                dVal = iv;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-60,-25,-116}, 131).equals(k)) {
                iv = Math.max(1L, Math.min(9999L, iv));
                dVal = iv;
            } else {
                handleSetLevel(valStr);
                return;
            }
            boolean hasProc = ensureAttached();
            int wrote = 0;
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{35,-52,-18,-123}, 100).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{102,5,18}, 33).equals(k) ? gemCount : hitCount);
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-125,-87,78,110,22,59,-34,-24,-122,-104}, 205) + cnt);
                    return;
                }
                wrote = writeHitsForKind(dVal, k);
            }
            boolean prefOk = false;
            int extraPrefOk = 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-99,-76}, 147).equals(k)) {
                prefOk = writeRocketHitPrefsSafe((int) iv, -1);
                if (freezeGoldOn) freezeGoldVal = dVal;
            } else {
                extraPrefOk = writePrefTargetsSafe(prefGemTargets, dVal);
                if (freezeGemOn) freezeGemVal = dVal;
            }
            if (wrote == 0 && !prefOk && extraPrefOk == 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{12,20,-56,-42,-96,-118,35,112,46,3,20,-5,-55,-4,-77,115,77,120,81,-74,-63,-75,-125,50,-45,-54,-50,-82,-20,-71,-97,101,9,27,30,-24,-58,-28,-94,110,77}, 73));
                return;
            }
            emit(com.pp.gossiphub.Guard.d(new byte[]{65,73}, 22) + Math.max(wrote, (prefOk || extraPrefOk > 0) ? 1 : 0) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!isGossipMode()) {
            List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{117,30,60,-53}, 50).equals(k) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-17,-126,-85}, 168).equals(k) ? prefGemTargets : prefEnTargets);
            int prefWrote = writePrefTargetsSafe(pts, dVal);
            boolean hasProc = ensureAttached();
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{12,37,-59,-20}, 75).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{32,-61,-24}, 103).equals(k) ? gemCount : hitCount);
            int memWrote = 0;
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-53,-31,-122,-90,94,115,102,16,62,-32}, 133) + cnt);
                    return;
                }
                memWrote = writeHitsForKind(dVal, k);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{0,24,-45,-50,-96,-103,-33,47,29,49,20,-20,-36,-8,-98,120,21}, 69) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-24,-63,38,81,37,19,-94,67,90,126,-34,92,73,47,21,-71,-21,-82,-104,118,20,18,30,-3}, 200));
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{98,11,47,-58}, 37).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-33,-14,-101}, 152).equals(k) && freezeGemOn) freezeGemVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{34,-56,-32,-106,-92,91}, 103).equals(k) && freezeEnOn) freezeEnVal = dVal;
            emit(com.pp.gossiphub.Guard.d(new byte[]{-38,-48}, 141) + Math.max(memWrote, prefWrote) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-12,-84,-88,97,94,63,2,-6,-119,-128,-122,116,71,43,17,-94,-56,-77,-1,-112,114,72,123,8,-20,-42,-71,-97,123,83}, 177));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-28,-115,-83,68}, 163).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-1,-110,-69}, 184).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{21,19,-38,-52,-68,-53,75,92,60,8,-90,-10,-67,-115,97,1,1,51,18,-67,-38,-78,-120,106,76}, 80));
            return;
        }
        if (cnt > 150 && !force) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{108,4,37,59,-63,-18,-123,-75,89,69}, 34) + cnt);
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{47,-56,-22,-127}, 104).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66).equals(k)) {
            refreshCachedNumTStr(Math.round(dVal));
        }
        int wrote = writeHitsForKind(dVal, k);
        if (com.pp.gossiphub.Guard.d(new byte[]{-105,-96,66,105}, 208).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-31,-128,-87}, 166).equals(k) && freezeGemOn) freezeGemVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{26,48,-40,-18,-100,-93}, 95).equals(k) && freezeEnOn) freezeEnVal = dVal;
        emit(com.pp.gossiphub.Guard.d(new byte[]{54,-4}, 97) + wrote + "|" + formatNum(dVal) + "|" + k);
    }

    private static void handleFreeze(String valStr, boolean on, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{8,34,-50,-8,-114,-79}, 77) : kind.trim().toUpperCase();
        if (!on) {
            if (com.pp.gossiphub.Guard.d(new byte[]{41,-62,-32,-113}, 110).equals(k)) freezeGoldOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{123,30,55}, 60).equals(k)) freezeGemOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{33,-44,-30,-103,-85}, 114).equals(k)) serveLockOn = false;
            else freezeEnOn = false;
            if (!freezeEnOn && !freezeGoldOn && !freezeGemOn && !serveLockOn) stopFreeze();
            emit(com.pp.gossiphub.Guard.d(new byte[]{56,-31,-116,-89,-54,101}, 126) + k);
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-15,-81}, 180) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{117,29,-32,-110,-65,-97,123,14,63,25,-27,-60,-96,-122,96}, 85));
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{-56,-1,-117,-82,82}, 155).equals(k)) {
            if (!isGossipMode()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{57,-25,-23,-68,-118,97,83,117,55,-4,-37,-65,-48,99,65,46,7,-85,-61,-70,-56,104,72,41,29,-93,-60,-82,-110,-33,89,82,47,8,-13,-55,-8,-65,119,71,54,28,-32}, 124));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{16,9,-91,-49}, 86) + sv + com.pp.gossiphub.Guard.d(new byte[]{-39,-105,-90,80,119,5,35}, 165) + (res != null ? res[0] : 0) + "|" + (res != null ? res[2] : 0));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-8,-111,-79,88}, 191).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-28,-121,-84}, 163).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{12,20,-45,-57,-75,-60,-31,-72,-32,64,62,-21,-55,-77,-37,73,64,54,20,-74,-12,-72,-97,50,87,57,29,-3,-39}, 73));
            return;
        }
        if (cnt > 250) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{7,45,-62,-30,-102,-73,90,108,2,28}, 73) + cnt);
            return;
        }
        double fv;
        try { fv = Double.parseDouble(valStr.trim()); } catch (Throwable t) { fv = 999.0; }
        if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{-46,-5,-97,-74}, 149).equals(k)) fv = Math.max(0.0, Math.min(99999999.0, Math.round(fv)));
            else fv = Math.max(1.0, Math.min(9999.0, Math.round(fv)));
        }
        if (!isScannerGame() && (com.pp.gossiphub.Guard.d(new byte[]{28,53,-43,-4}, 91).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{-16,-109,-72}, 183).equals(k))) {
            refreshCachedNumTStr(Math.round(fv));
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{50,-37,-1,-106}, 117).equals(k)) {
            freezeGoldVal = fv;
            freezeGoldOn = true;
        } else if (com.pp.gossiphub.Guard.d(new byte[]{96,3,40}, 39).equals(k)) {
            freezeGemVal = fv;
            freezeGemOn = true;
        } else {
            freezeEnVal = fv;
            freezeEnOn = true;
        }
        writeHitsForKind(fv, k);
        startFreezeThreadIfNeeded();
        emit(com.pp.gossiphub.Guard.d(new byte[]{34,-1,-109,-67}, 100) + formatNum(fv) + "|" + k);
    }

    private static void startFreezeThreadIfNeeded() {
        if (freezeThread == null || !freezeThread.isAlive()) {
            freezeThread = new Thread(() -> {
                Thread.currentThread().setPriority(Thread.MIN_PRIORITY);
                while (freezeEnOn || freezeGoldOn || freezeGemOn || serveLockOn) {
                    try {
                        if (targetPid <= 0 || !new File(com.pp.gossiphub.Guard.d(new byte[]{92,-30,-61,-65,-116,33}, 115) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-9,-102,115,88}, 216)).exists()) {
                            freezeEnOn = false; freezeGoldOn = false; freezeGemOn = false; serveLockOn = false;
                            break;
                        }
                        if (freezeEnOn) writeHitsForKind(freezeEnVal, com.pp.gossiphub.Guard.d(new byte[]{-13,-101,-79,65,117,8}, 182));
                        if (freezeGoldOn) writeHitsForKind(freezeGoldVal, com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213));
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
                    shProc = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-91,-99}, 214) });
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{123,95,32,26,-6,-115,-72,-118,122,9}, 18) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{113,28,45,-60,-27}, 48)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{-84,-118,115,87,53,64,11,-1,-51,-4}, 197) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-10,-123,-74,93,122}, 183)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{31,-5,-60,-90,-122,49,67,56,7,-3,-55,-21}, 118) + fx + " " + fy + " " + fx + " " + fy + com.pp.gossiphub.Guard.d(new byte[]{60,13,111,73,-110}, 28);
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{85,96,17,56,-39}, 20)));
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
                            String c = com.pp.gossiphub.Guard.d(new byte[]{16,-10,-57,-93,-127,52,71,51,1,-80}, 121) + tapX + " " + tapY + "\n";
                            os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-36,-17,-104,-77,80}, 157)));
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{-26,-110,-103,53,95}, 167) + tapX + "|" + tapY);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{51,23,-24,-62,-94,-43,96,82,34,81}, 90) + sx + " " + sy + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-3,-120,-71,80,113}, 188)));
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
                        if (b.code.equals(com.pp.gossiphub.Guard.d(new byte[]{26,-69}, 121) + a.code)) {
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
                        String prevCode = pfx + String.format(java.util.Locale.US, com.pp.gossiphub.Guard.d(new byte[]{56,12,105,30}, 29), lv - 1);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{23,-13,-52,-82,-114,57,76,54,6,-75}, 126) + tx + " " + ty + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{112,3,44,-57,-28}, 49)));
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
        String cmd = com.pp.gossiphub.Guard.d(new byte[]{78,40,21,-15,-41,-30,-110,119,118,78,56,92}, 39) + x1 + " " + y1 + " " + x2 + " " + y2 + com.pp.gossiphub.Guard.d(new byte[]{24,102,79,-91,-66}, 56);
        os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-50,-3,-114,-91,66}, 143)));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-19,-111,114,112,93,114}, 194) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{72,-21,-64,-87}, 103), "r");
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-117,-77,-112,110,67,16}, 164) + pid + com.pp.gossiphub.Guard.d(new byte[]{-32,-125,104,65}, 207), "r");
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

        final byte[] bMapItems = com.pp.gossiphub.Guard.d(new byte[]{15,-34,-51,-34,-82,-76,104,94,55,10}, 98).getBytes(com.pp.gossiphub.Guard.d(new byte[]{80,99,12,39,-60}, 17));
        final byte[] bItems = com.pp.gossiphub.Guard.d(new byte[]{-88,-69,106,86,36,13,12}, 197).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-16,-125,-84,71,100}, 177));
        final byte[] bEmpty = com.pp.gossiphub.Guard.d(new byte[]{92,15,10,-29,-35,-72,-110,73,70,61,9,-14}, 49).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-110,-95,82,121,6}, 211));
        final byte[] bCode = com.pp.gossiphub.Guard.d(new byte[]{57,44,-15,-34,-76,-118}, 84).getBytes(com.pp.gossiphub.Guard.d(new byte[]{49,-36,-19,-124,-91}, 112));
        final byte[] bPos = com.pp.gossiphub.Guard.d(new byte[]{-25,-10,-72,-120,117,76,48,10,-19,-49}, 138).getBytes(com.pp.gossiphub.Guard.d(new byte[]{17,60,-51,-28,-123}, 80));
        final byte[] bX = com.pp.gossiphub.Guard.d(new byte[]{-71,-84,106}, 212).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-64,-13,-4,-105,-76}, 129));
        final byte[] bY = com.pp.gossiphub.Guard.d(new byte[]{53,40,-17}, 88).getBytes(com.pp.gossiphub.Guard.d(new byte[]{123,10,59,-34,-1}, 58));
        final byte[] bComp = com.pp.gossiphub.Guard.d(new byte[]{117,104,53,26,-7,-61,-67,-97,117,65,58,30}, 24).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-120,-69,68,111,12}, 201));
        final byte[] bOrders = com.pp.gossiphub.Guard.d(new byte[]{76,31,48,12,-7,-39,-87,-119}, 33).getBytes(com.pp.gossiphub.Guard.d(new byte[]{113,28,45,-60,-27}, 48));
        final byte[] bSlotCount = com.pp.gossiphub.Guard.d(new byte[]{-41,-122,-117,123,89,33,55,-4,-57,-65,-124}, 186).getBytes(com.pp.gossiphub.Guard.d(new byte[]{103,22,39,-54,-21}, 38));
        final byte[] bReqs = com.pp.gossiphub.Guard.d(new byte[]{-72,-85,97,87,32,5,-26,-36,-88,-127,110,68,61,27}, 213).getBytes(com.pp.gossiphub.Guard.d(new byte[]{35,-46,-29,-10,-105}, 98));
        final byte[] bState = com.pp.gossiphub.Guard.d(new byte[]{118,101,42,12,-10,-62,-80}, 27).getBytes(com.pp.gossiphub.Guard.d(new byte[]{13,56,-55,-32,-127}, 76));
        final byte[] bWP = com.pp.gossiphub.Guard.d(new byte[]{6,-43,-54,-89,-125,99,114,33,10,-27,-55,-76,-113,-97,116,78,40}, 107).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-57,-10,-121,-86,75}, 134));
        final byte[] bCodeKey = com.pp.gossiphub.Guard.d(new byte[]{61,-14,-40,-66}, 126).getBytes(com.pp.gossiphub.Guard.d(new byte[]{50,-63,-14,-103,-90}, 115));
        final byte[] bRest = com.pp.gossiphub.Guard.d(new byte[]{-87,-68,107,85,37,50,44,-8,-49,-81,-76,108,85,53,19,-25}, 196).getBytes(com.pp.gossiphub.Guard.d(new byte[]{21,32,-47,-8,-103}, 84));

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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{9,53,22,-20,-63,-18}, 38) + pid + com.pp.gossiphub.Guard.d(new byte[]{-104,-69,-112,121}, 183), "r");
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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-3,-127,98,64,45,66}, 210) + pid + com.pp.gossiphub.Guard.d(new byte[]{-97,-94,-117,96}, 176), "r");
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
            byte[] pat = String.valueOf(val).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-17,-98,-81,66,99}, 174));
            List<long[]> ranges = readWritableRanges(targetPid, true);
            RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{2,60,25,-27,-54,-25}, 45) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{30,61,10,-29}, 49), "r");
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
        return writeHitsForKind(dVal, com.pp.gossiphub.Guard.d(new byte[]{44,-58,-30,-108,-94,93}, 105));
    }

    private static int writeHitsForKind(double dVal, String kind) {
        long[] addrs = com.pp.gossiphub.Guard.d(new byte[]{83,124,30,53}, 20).equals(kind) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{46,-51,-22}, 105).equals(kind) ? gemAddrs : (com.pp.gossiphub.Guard.d(new byte[]{50,-40,-22,-98,-74}, 126).equals(kind) ? levelAddrs : hitAddrs));
        byte[] types = com.pp.gossiphub.Guard.d(new byte[]{98,11,47,-58}, 37).equals(kind) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{34,-63,-18}, 101).equals(kind) ? gemTypes : (com.pp.gossiphub.Guard.d(new byte[]{85,125,1,51,-39}, 25).equals(kind) ? levelTypes : hitTypes));
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{91,116,22,61}, 28).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{18,49,-34}, 85).equals(kind) ? gemCount : (com.pp.gossiphub.Guard.d(new byte[]{-11,-99,-95,83,121}, 185).equals(kind) ? levelCount : hitCount));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{67,-5,-40,-90,-117,40}, 108) + pid + com.pp.gossiphub.Guard.d(new byte[]{-113,-46,-69,-112}, 160), com.pp.gossiphub.Guard.d(new byte[]{21,-15}, 103));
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
        return com.pp.gossiphub.Guard.d(new byte[]{-1,-60}, 144);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-6,-94,-82,121,73,44,28,-72,-12,-71,-100,122,19,48,30,-1,-36,-70,-51,101,88,106,6,-26,-53,-65,-59,98,76,48,65,-57,-16,-51,-82,-107,107,26,17,25,-27,-44,-70,-122}, 191));
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-120,-112}, 205) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{87,-1,-58,-12,-99,125,69,112,29,-5,-61,-94,-126,100,78}, 119));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-48,-56,-100,-126,116,94,111,41,-30,-33,-72,-125,121,8,15,7,-9,-58,-84,-112,33,66,80,63,15,-8,-101,-68,-112,106,68,34,89,-76,-57,-70,-108,126,15,58,12,-4,-117,-117,-103,120,75,63,69,-41,-58,-80,-105,101}, 149));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{-31,-108,-94,89,107,18,35,-64,-42}, 178) + res[0] + "|" + res[1] + "|" + res[2] + "|" + targetCoins);
    }

    private static List<long[]> readServeLuaRanges(int pid) throws Exception {
        List<long[]> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-109,-85,-120,118,91,120}, 188) + pid + com.pp.gossiphub.Guard.d(new byte[]{29,60,17,-1,-35}, 50)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{110,31,-5,-122,-70,-55}, 78))) continue;
                if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{70,-20,-62,-80,-54}, 105)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{108,17,-8,-45,-53,-69,-112,51}, 67)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-88,-48,-96,-118,103,77,51,79}, 135))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{45,9,-21,-48,-84,-113,46}, 73)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{78,30,-18,-42}, 96)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{110,48,26,-8,-60}, 64))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-79,-33,-81,-120}, 159)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-92,-101,104}, 177)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{27,-22,-48,-70,-109,120}, 122))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-48,-91,-103}, 152)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{74,44,6,-18,-51,-81,-113,-100,118,79,51,22,-1}, 38)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{30,23,-9,-61,-94,-117}, 69))) {
                    continue;
                }
                int sp = line.indexOf(' ');
                int dash = line.indexOf('-');
                if (dash <= 0 || sp <= dash) continue;
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{-31,-81,-48}, 189), 6);
                boolean isBareAnon = (toks.length < 6 || toks[5].trim().length() == 0);
                boolean isLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{54,-19,-59,-91,-121,50,106,35,8,-37}, 109))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-86,-124,102,70,125,10,-20,-58,-96,-67,108,65,83,50,18,-1,-26}, 172))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{118,45,5,-27,-57,-14,-108,101,80,32,12}, 45))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{30,5,-19,-51,-81,-38,-107,123,80,61,23,-10,-42,-69}, 69))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-57,-45,-65,-104,104,106}, 156));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-18,-112,-115,113,94,115}, 193) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-94,-63,-82,-121}, 141), com.pp.gossiphub.Guard.d(new byte[]{-93,-121}, 209));
            java.nio.channels.FileChannel ch = raf.getChannel();
            byte[] buf = new byte[1048576];
            ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);

            long[] sCodeMap = new long[32]; int nCodeMap = 0;
            long[] sPrice = new long[32]; int nPrice = 0;
            long[] sColl = new long[32]; int nColl = 0;
            long[] sSell = new long[32]; int nSell = 0;
            long gold500Ptr = 0L;

            byte[] bCodeMap = com.pp.gossiphub.Guard.d(new byte[]{10,-39,-52,-80,-122,111,98,47,59,27,-34,-45,-75,-100,112,95,26,23,-27}, 103).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bPrice = com.pp.gossiphub.Guard.d(new byte[]{-10,-73,-115,96,71}, 166).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bColl = com.pp.gossiphub.Guard.d(new byte[]{12,1,-31,-64,-82,-119,125,122,34,17,-28,-42,-89,-111}, 79).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bGold500 = com.pp.gossiphub.Guard.d(new byte[]{-41,-96,-126,105,1,126,90,-71}, 176).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell1 = com.pp.gossiphub.Guard.d(new byte[]{43,-14,-38,-71,-99,125,85,1,2,-26,-51,-88}, 120).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell2 = com.pp.gossiphub.Guard.d(new byte[]{-19,-64,-51,-72,-112,119,83,55,31,-57,-60,-68,-105,118}, 128).getBytes(java.nio.charset.StandardCharsets.US_ASCII);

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
                                        if (cur != null && cur.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-13,-36,-66,-107,61}, 148))) {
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
