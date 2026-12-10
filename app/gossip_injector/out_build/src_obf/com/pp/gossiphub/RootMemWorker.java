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
    private static volatile String activeGameId = com.pp.gossiphub.Guard.d(new byte[]{74,35,24,-7,-64,-72,-113,103,87,38,12,-16}, 45);
    private static volatile String activeGamePkg = com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-62,-85,-97,107,78,45,8,-27,-62,-75,-53,99,76,49,18,-23,-17,-42,-68,-114,121,85,43}, 51);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{0,24,-60,-41,-96,-110,-101,62,94,52,30,-7,-46,-8,-111,119,92,56,22,-10}, 69));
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
            BufferedReader in = new BufferedReader(new InputStreamReader(inStream, com.pp.gossiphub.Guard.d(new byte[]{-59,-5,-120,-64,52}, 144)));
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) continue;
                String[] parts = line.split(com.pp.gossiphub.Guard.d(new byte[]{9,8}, 85), -1);
                String cmd = parts[0];
                if (com.pp.gossiphub.Guard.d(new byte[]{15,40,-43,-17}, 94).equals(cmd)) {
                    stopFreeze();
                    stopAutoTap();
                    break;
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-48,-25,-107,-89,-66,83,120}, 131).equals(cmd) && parts.length >= 3) {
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
                } else if (com.pp.gossiphub.Guard.d(new byte[]{63,-55,-24,-102,-71,81}, 126).equals(cmd)) {
                    handleAttach();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{7,48,-48,-20,-99,-89,73,81,122}, 70).equals(cmd)) {
                    handleAutoFind();
                } else if (com.pp.gossiphub.Guard.d(new byte[]{61,-53,-2,-119,-65}, 111).equals(cmd)) {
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
                    emit(com.pp.gossiphub.Guard.d(new byte[]{34,-12,-11,-125,-74,65,119}, 105));
                } else if (com.pp.gossiphub.Guard.d(new byte[]{78,127,26,52}, 29).equals(cmd) && parts.length >= 3) {
                    String skind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-16,-102,-74,64,118,9}, 181);
                    handleScan(parts[1], parts[2], skind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{44,-40,-6,-110,-76,92}, 126).equals(cmd) && parts.length >= 2) {
                    String rkind = parts.length >= 3 ? parts[2] : com.pp.gossiphub.Guard.d(new byte[]{-114,-92,76,122,0,63}, 203);
                    handleRefine(parts[1], rkind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-50,-7,-113}, 157).equals(cmd) && parts.length >= 2) {
                    boolean force = parts.length >= 3 && "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109}, 153);
                    handleSet(parts[1], force, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{99,10,58,-46,-32,-114,-68,76,100}, 48).equals(cmd) && parts.length >= 2) {
                    handleSetLevel(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-45,-1,-128,-67,89,115,10,38,-59}, 145).equals(cmd) && parts.length >= 4) {
                    handleBoostAll(parts[1], parts[2], parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{76,123,15,42,-34,-27,-101,-73,88,101,1}, 31).equals(cmd) && parts.length >= 2) {
                    handleServeBoost(parts[1]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{75,114,2,42,-57,-29,-105,-76,84}, 24).equals(cmd) && parts.length >= 2) {
                    try {
                        int ms = Integer.parseInt(parts[1].trim());
                        tapMs = Math.max(150, Math.min(1200, ms));
                        emit(com.pp.gossiphub.Guard.d(new byte[]{-14,-112,-101,-126}, 161) + tapMs);
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{34,-47,-25,-124,-70,-70}, 100).equals(cmd) && parts.length >= 3) {
                    boolean on = "1".equals(parts[2]);
                    String kind = parts.length >= 4 ? parts[3] : com.pp.gossiphub.Guard.d(new byte[]{10,32,-56,-2,-116,-77}, 79);
                    handleFreeze(parts[1], on, kind);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-110,-82,80,74,110}, 194).equals(cmd) && parts.length >= 5) {
                    try {
                        popL = Integer.parseInt(parts[1].trim());
                        popT = Integer.parseInt(parts[2].trim());
                        popR = Integer.parseInt(parts[3].trim());
                        popB = Integer.parseInt(parts[4].trim());
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-64,-11,-21,-111,-87,93,107}, 129).equals(cmd) && parts.length >= 6) {
                    handleAutoTap(parts[1], parts[2], parts[3], parts[4], parts[5]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-107,-90,70,126,4,46,-34}, 212).equals(cmd) && parts.length >= 4) {
                    handleAutoTap(parts[1], parts[2], com.pp.gossiphub.Guard.d(new byte[]{117,91,-70}, 76), com.pp.gossiphub.Guard.d(new byte[]{-84,-118,-21,-54}, 157), parts[3]);
                } else if (com.pp.gossiphub.Guard.d(new byte[]{-110,-76,-80,78,98,29,46,-50,-10,-116,-74,70}, 193).equals(cmd)) {
                    stopAutoTap();
                    emit(com.pp.gossiphub.Guard.d(new byte[]{97,107,34,77}, 32));
                } else {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-125,-103,81,77,41,15,-17,-24,-48,-3,-97,116,87,52,25,-7,-46}, 198));
                }
            }
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{49,-17}, 116) + t.getMessage());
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
            return new String(b, 0, end, com.pp.gossiphub.Guard.d(new byte[]{41,-49,-4,-12,-64}, 124)).trim();
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    private static boolean isRocketHit() {
        return com.pp.gossiphub.Guard.d(new byte[]{-44,-86,-121,104,71,53,8,22,-22}, 166).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{18,-1,-62,-32,-97,99,72,33,12,-4,-119,-82,-116,112}, 113).equals(activeGamePkg);
    }

    private static boolean isCcMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-23,-63,-87,-120,117,70,54,22,-21,-46,-91,-83}, 138).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{46,3,-26,-124,-101,-119,126,97,36,9,-22,-52,-90,-50,-68,118,92,51,8,-39,-53,-83,-98,101,80,38}, 77).equals(activeGamePkg);
    }

    private static boolean isCmtMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-88,-104,112,88,51,9,-24,-51,-83,-121,115}, 203).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-7,-42,-75,-39,123,76,39,7,-9,-61,-87,-101,111,74,98,8,-8,-48,-72,-109,105,72,45,13,-25,-45}, 154).equals(activeGamePkg);
    }

    private static boolean isPinJamMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-74,-116,106,73,35,12}, 198).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{77,34,1,-91,-38,-96,-122,41,76,36,9}, 46).equals(activeGamePkg);
    }

    private static boolean isDragonDownMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{121,78,58,29,-10,-42,-77,-103,98,90}, 29).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-29,-16,-45,-13,-101,122,87,60,86,-13,-60,-76,-109,124,92,53,31,-8,-64}, 128).equals(activeGamePkg);
    }

    private static boolean isWaveholdMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-46,-91,-107,103,73,47,51,26}, 165).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{63,20,-9,-105,-71,-103,114,27,53,10,-1,-97,-89,-125,125}, 92).equals(activeGamePkg);
    }

    private static boolean isCrazyAimMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-59,-73,-123,121,91,32,9,18}, 166).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-58,-85,-114,44,70,33,50,27,-77,-33,-87,-101,99,65,121,23,-4,-39}, 165).equals(activeGamePkg);
    }

    private static boolean isPenguinFrostMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-96,-118,96,74,57,2,-28,-49,-70,-120,117,81}, 208).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{53,26,-7,-99,-94,-108,126,72,59,4,-30,-123,-84,-101,103,84,50,75,-30,-62,-82,-115,46,123,89}, 86).equals(activeGamePkg);
    }

    private static boolean isDeepSeaDiverMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{-79,-111,118,66,34,21,-18,-54,-92,-102,110,88}, 213).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-59,-86,-119,45,70,36,5,15,-80,-50,-71,-102,52,93,49,1,-13,-57,-6,-105,117}, 166).equals(activeGamePkg);
    }

    private static boolean isGossipMode() {
        return com.pp.gossiphub.Guard.d(new byte[]{12,-27,-38,-69,-114,118,77,37,17,-32,-50,-78}, 107).equals(activeGameId) || com.pp.gossiphub.Guard.d(new byte[]{-29,-16,-45,-13,-111,126,72,62,29,-16,-41,-72,-111,96,28,54,31,-4,-35,-92,-100,99,75,59,10,-24,-44}, 128).equals(activeGamePkg);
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
        if (isRocketHit()) return com.pp.gossiphub.Guard.d(new byte[]{-47,-51,-94,-117,-102,106,29,20,18,-18}, 131);
        if (isCcMode()) return com.pp.gossiphub.Guard.d(new byte[]{-57,-53,-93,-114,115,63,125,47,9,-14,-55,-68,-118}, 132);
        if (isCmtMode()) return com.pp.gossiphub.Guard.d(new byte[]{12,28,-12,-36,-65,-123,41,101,46,8,-32,-42,-29,-74,120,67,80,49,19}, 79);
        if (isPinJamMode()) return com.pp.gossiphub.Guard.d(new byte[]{98,56,30,-81,-28,-84,-127}, 50);
        if (isDragonDownMode()) return com.pp.gossiphub.Guard.d(new byte[]{126,43,25,-16,-39,-69,-44,87,93,38,30}, 58);
        if (isWaveholdMode()) return com.pp.gossiphub.Guard.d(new byte[]{39,-18,-40,-88,-124,100,70,45,82,-53,-57,-74,-112,35,113,53,1,17,-6}, 112);
        if (isCrazyAimMode()) return com.pp.gossiphub.Guard.d(new byte[]{-115,-97,109,81,51,73,-55,-50,-85}, 206);
        if (isPenguinFrostMode()) return com.pp.gossiphub.Guard.d(new byte[]{11,31,-9,-33,-94,-97,123,20,21,0,-2,-61,-69,-50,75,77,39,6}, 91);
        if (isDeepSeaDiverMode()) return com.pp.gossiphub.Guard.d(new byte[]{19,19,-16,-60,-13,-95,116,81,111,42,-28,-38,-82,-104}, 87);
        if (isGossipMode()) return com.pp.gossiphub.Guard.d(new byte[]{-32,-87,-106,119,74,50,65,-56,-2,-52,-65,-109,105}, 167);
        return activeGameId.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-3,-72,-107,114}, 186) : activeGameId;
    }

    private static boolean findTargetProcess() {
        File procDir = new File(com.pp.gossiphub.Guard.d(new byte[]{89,-27,-58,-68,-111}, 118));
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
            File cmdFile = new File(e, com.pp.gossiphub.Guard.d(new byte[]{60,19,-7,-48,-78,-108,124}, 95));
            if (!cmdFile.exists()) continue;
            String cmd = readCmdline(cmdFile);
            if (singleProc) {
                if (activeGamePkg.equals(cmd)
                        || (isRocketHit() && com.pp.gossiphub.Guard.d(new byte[]{12,-31,-64,-30,-103,101,74,35,2,-14,-117,-84,-118,118}, 111).equals(cmd))
                        || (isCcMode() && com.pp.gossiphub.Guard.d(new byte[]{126,83,54,84,-53,-39,-82,-79,116,89,58,28,-10,-98,-116,-122,108,67,56,41,-5,-35,-82,-107,96,86}, 29).equals(cmd))
                        || (isCmtMode() && com.pp.gossiphub.Guard.d(new byte[]{-73,-100,127,31,61,22,-3,-39,-87,-103,115,93,41,0,-88,-58,-74,-102,114,85,47,50,23,-13,-39,-87}, 212).equals(cmd))
                        || (isPinJamMode() && com.pp.gossiphub.Guard.d(new byte[]{20,-7,-40,-6,-125,123,95,126,5,-17,-64}, 119).equals(cmd))
                        || (isDragonDownMode() && com.pp.gossiphub.Guard.d(new byte[]{41,6,-27,-119,-95,-124,105,70,108,5,-14,-2,-39,-78,-110,127,85,46,22}, 74).equals(cmd))
                        || (isWaveholdMode() && com.pp.gossiphub.Guard.d(new byte[]{14,-29,-58,-28,-120,102,67,104,4,-3,-50,-20,-106,108,108}, 109).equals(cmd))
                        || (isCrazyAimMode() && com.pp.gossiphub.Guard.d(new byte[]{19,-32,-61,-29,-117,106,71,44,70,-28,-44,-92,-98,122,12,32,9,18}, 112).equals(cmd))
                        || (isPenguinFrostMode() && com.pp.gossiphub.Guard.d(new byte[]{-8,-43,-76,-42,103,83,59,19,-26,-37,-65,-34,105,92,34,31,-1,-124,-81,-119,107,74,107,0,-28}, 155).equals(cmd))
                        || (isDeepSeaDiverMode() && com.pp.gossiphub.Guard.d(new byte[]{40,5,-28,-122,-93,-125,96,84,109,17,-28,-63,-111,-70,-108,106,94,40,87,-4,-48}, 75).equals(cmd))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                }
            } else {
                if (com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-63,-82,-104,110,77,32,7,-24,-63,-80,-52,102,79,76,45,20,-20,-45,-69,-117,122,88,36,79,-45,-46,-65,-108}, 48).equals(cmd)
                        || (cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{-2,-41,-92,-123,124,68,59,19,-29,-46,-96,-100}, 153)) && cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{117,41,-20,-63,-82}, 79)))) {
                    try {
                        gamePid = Integer.parseInt(name);
                        gameName = cmd;
                        break;
                    } catch (Throwable ignored) {}
                } else if (com.pp.gossiphub.Guard.d(new byte[]{27,-8,-37,-5,-103,118,64,54,21,-24,-49,-96,-119,120,4,46,7,-12,-43,-84,-108,107,67,51,2,16,-20}, 120).equals(cmd) || cmd.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-50,-77,-84,-105,109,84,58,8,-5,-41,-91}, 130))) {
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{94,70}, 27) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{97,9,12,-66,-45,-77,-113,58,75,45,25,-8,-36,-70,-108}, 65));
                return;
            }
            if (singleProc || targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{90,56,-1,-48,-71}, 96)) || attempt == 4) {
                break;
            }
            try { Thread.sleep(350); } catch (InterruptedException ignored) { break; }
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{126,49}, 46) + targetPid + "|" + targetProcName);
    }

    private static boolean ensureAttached() {
        if (isScannerGame()) {
            if (targetPid > 0 && new File(com.pp.gossiphub.Guard.d(new byte[]{-96,-34,-65,-125,104,5}, 143) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-97,-94,-113,125,95}, 176)).exists()) {
                return true;
            }
        } else if (targetPid > 0 && targetProcName.endsWith(com.pp.gossiphub.Guard.d(new byte[]{75,-41,-50,-93,-120}, 113)) && new File(com.pp.gossiphub.Guard.d(new byte[]{90,-28,-63,-67,-110,63}, 117) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{17,48,29,-21,-55}, 62)).exists()) {
            return true;
        }
        int prevPid = targetPid;
        boolean ok = findTargetProcess();
        if (ok && targetPid != prevPid) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-12,-65}, 164) + targetPid + "|" + targetProcName);
        }
        return ok;
    }

    private static List<long[]> readWritableRanges(int pid, boolean strictHeapOnly) throws Exception {
        List<long[]> out = new ArrayList<>();
        List<long[]> anonFallback = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-87,-43,-74,-116,97,14}, 134) + pid + com.pp.gossiphub.Guard.d(new byte[]{98,1,-22,-38,-70}, 77)));
        String line;
        while ((line = br.readLine()) != null) {
            if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{72,-11,-47,-24,-108,35}, 104))) continue;
            if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{14,36,58,8,-78}, 33)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{17,46,5,-24,-50,-68,-107,56}, 62)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-20,-108,100,78,91,49,15,-77}, 195))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-49,-85,-123,126,78,45,72}, 171)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-68,-48,-96,-124}, 146)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-88,-54,-96,-122,122}, 134))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-43,-95,-122}, 149)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-98,125,78}, 203)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{65,76,54,16,-7,-42}, 32))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-69,-117}, 138)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-93,-121,111,65,36,4,-26,-53,-81,-108,106,73,38}, 207)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{46,-25,-57,-77,-110,123}, 117))) {
                continue;
            }
            boolean isNamedLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{117,44,2,-28,-60,-13,-124,110,68,38,59,-18,-61,-83,-116,-112,125,96}, 46))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-29,-74,-104,122,90,105,63,-12,-35,-112}, 184))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-25,-70,-108,118,86,109,5,-10,-63,-73,-99}, 188))
                    || line.contains(com.pp.gossiphub.Guard.d(new byte[]{125,36,10,-20,-52,-5,-118,-102,115,92,48,23,-11,-38}, 38));
            if (!isNamedLuaHeap) {
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{64,72,113}, 28), 6);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{96,56,36,-19,-46,-77,-74,-114,61,116,58,8,-5,-41,-91,-42,124,71,115,28,-2,-60,-17,-100,120,66,37,3,-25,-49}, 37));
            return;
        }
        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            RandomAccessFile memProbe = null;
            try {
                memProbe = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{84,-22,-53,-73,-108,57}, 123) + pid + com.pp.gossiphub.Guard.d(new byte[]{-9,-102,115,88}, 216), com.pp.gossiphub.Guard.d(new byte[]{-37,-65}, 169));
            } catch (Throwable permEx) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{91,65,14,20,-11,-51,-9,-95,91,21,6,28,-3,-59,-16,-99,107,92,57,2,-8,-52,-84,-57,46,81,49,17,-20,-127,-110,-80,-111,105,28,20,52,-71,-47,-71,-42,67,121,115,33,-12,-60,-69,-121,99,75,56,67}, 30));
                return;
            } finally {
                if (memProbe != null) try { memProbe.close(); } catch (Throwable ignored) {}
            }
            final List<long[]> ranges = readWritableRanges(pid, true);
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-21,-79,-94,100,10,59,13,-26,-62,-92,-122,111,71,97,13,26,-13,-46,-82,-126,58,64,61,3}, 174));
                return;
            }

            final byte[] bEnergy = com.pp.gossiphub.Guard.d(new byte[]{61,25,-13,-57,-77,-118}, 88).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-50,-3,-114,-91,66}, 143));
            final byte[] bEnergyVal = com.pp.gossiphub.Guard.d(new byte[]{123,83,57,9,-3,-64,-114,-106,122,64,49}, 30).getBytes(com.pp.gossiphub.Guard.d(new byte[]{31,46,-33,-14,-109}, 94));
            final byte[] bLastEnergy = com.pp.gossiphub.Guard.d(new byte[]{59,42,-8,-46,-95,-123,85,65,43,31,-21,-46}, 86).getBytes(com.pp.gossiphub.Guard.d(new byte[]{29,40,-39,-16,-111}, 92));
            final byte[] bMValue = com.pp.gossiphub.Guard.d(new byte[]{29,-48,-40,-84,-128,126,79}, 112).getBytes(com.pp.gossiphub.Guard.d(new byte[]{103,22,39,-54,-21}, 38));
            final byte[] bAnimTo = com.pp.gossiphub.Guard.d(new byte[]{61,48,-25,-7,-87,-109,126,104,38,14,-21,-60,-80,-118,109,79,20,48}, 80).getBytes(com.pp.gossiphub.Guard.d(new byte[]{117,0,49,-40,-7}, 52));
            final byte[] bPropType = com.pp.gossiphub.Guard.d(new byte[]{121,107,40,22,-24,-46,-92,-127,109,103,43,1,-11}, 28).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-109,-94,83,102,7}, 210));
            final byte[] bGold = com.pp.gossiphub.Guard.d(new byte[]{-37,-76,-106,125}, 188).getBytes(com.pp.gossiphub.Guard.d(new byte[]{111,30,47,-62,-29}, 46));
            final byte[] bGd = com.pp.gossiphub.Guard.d(new byte[]{55,11}, 80).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-26,-107,-90,77,106}, 167));
            final byte[] bGem = com.pp.gossiphub.Guard.d(new byte[]{-43,-76,-99}, 178).getBytes(com.pp.gossiphub.Guard.d(new byte[]{104,27,36,-49,-20}, 41));
            final byte[] bFgem = com.pp.gossiphub.Guard.d(new byte[]{-10,-56,-85,-128}, 144).getBytes(com.pp.gossiphub.Guard.d(new byte[]{41,-44,-27,-116,-83}, 104));
            final byte[] bGemGive = com.pp.gossiphub.Guard.d(new byte[]{68,39,12,-33,-40,-41,-85,-103}, 35).getBytes(com.pp.gossiphub.Guard.d(new byte[]{126,13,62,-43,-14}, 63));
            final byte[] bGemBuy = com.pp.gossiphub.Guard.d(new byte[]{-1,-46,-69,-86,86,70,43}, 152).getBytes(com.pp.gossiphub.Guard.d(new byte[]{8,59,-60,-17,-116}, 73));
            final byte[] bGoldGive = com.pp.gossiphub.Guard.d(new byte[]{7,16,-14,-39,-125,-68,115,79,61}, 96).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-32,-109,-100,-73,84}, 161));
            final byte[] bGoldBuy = com.pp.gossiphub.Guard.d(new byte[]{-47,-70,-104,119,109,19,5,-10}, 182).getBytes(com.pp.gossiphub.Guard.d(new byte[]{5,48,-63,-24,-119}, 68));
            final byte[] bValueKey = com.pp.gossiphub.Guard.d(new byte[]{-51,-69,-107,109,82}, 187).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-1,-114,-65,82,115}, 190));

            final byte[] bLevel = com.pp.gossiphub.Guard.d(new byte[]{-15,-39,-83,-97,117}, 157).getBytes(com.pp.gossiphub.Guard.d(new byte[]{114,1,50,-39,-26}, 51));
            final byte[] bUserLevel = com.pp.gossiphub.Guard.d(new byte[]{-30,-59,-80,-122,95,87,39,21,-29}, 151).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-38,-23,-102,-79,94}, 155));
            final byte[] bExp = com.pp.gossiphub.Guard.d(new byte[]{-84,-112,119}, 201).getBytes(com.pp.gossiphub.Guard.d(new byte[]{52,-57,-16,-101,-72}, 117));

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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{10,52,17,-19,-62,-17}, 37) + pid + com.pp.gossiphub.Guard.d(new byte[]{-5,-98,119,92}, 212), "r");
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{5,57,26,-24,-59,-22}, 42) + pid + com.pp.gossiphub.Guard.d(new byte[]{2,33,14,-25}, 45), "r");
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{104,14,27,-74,-39}, 41) + ms + com.pp.gossiphub.Guard.d(new byte[]{75,102,9,-92,-49,-30,-115,32,83,126,17,-67,-41}, 55) + getGameMaxLevel());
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
            String coinsStr = (refGold >= 0) ? String.valueOf(refGold) : com.pp.gossiphub.Guard.d(new byte[]{71,-92}, 106);
            String gemsStr = (refGem >= 0) ? String.valueOf(refGem) : com.pp.gossiphub.Guard.d(new byte[]{50,19}, 31);
            emit(com.pp.gossiphub.Guard.d(new byte[]{31,59,-32}, 94) + hitCount + "|" + ms + "|" + enStr + "|" + coinsStr + "|" + gemsStr + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{109,59}, 40) + t.getMessage());
        }
    }

    private static File rocketHitPrefsFile() {
        File p1 = new File(com.pp.gossiphub.Guard.d(new byte[]{-110,-72,-102,110,88,119,19,-9,-63,-75,-36,113,94,61,65,-4,-62,-81,-128,111,93,102,15,-17,-47,-21,-112,106,64,50,58,26,-62,-52,-87,-97,127,75,120,21,-6,-39,-3,-128,126,83,36,11,-7,-126,-93,-125,125,6,49,84,-85,-44,-81,-125,120,69,77,46,15,-7,-35,-87,-41,96,90,58}, 189));
        if (p1.exists()) return p1;
        return new File(com.pp.gossiphub.Guard.d(new byte[]{107,7,-29,-43,-95,-16,-117,110,89,41,85,-87,-105,-76,-103,120,26,33,29,-14,-37,-86,-102,35,68,34,30,-90,-37,-81,-121,119,65,39,61,-15,-46,-38,-72,-114,51,88,53,20,-74,-59,-71,-106,127,86,38,95,-8,-58,-70,-61,122,25,100,25,-28,-58,-65,-128,118,83,48,4,-26,-20,-112,-91,-111,119}, 68));
    }

    private static int readIntPrefFromXml(String xml, String key, int defVal) {
        if (xml == null || key == null) return defVal;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{109,25,-31,-38,-111,-97,32,68,40,5,-30,-101,-25}, 81) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{-118,-101,-107,46,82,34,14,-12,-59,-126,-4,-43,49,4,6,29,-77,-98,-12,-87,103,25,125,78,-82}, 168))
                    .matcher(xml);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Throwable ignored) {}
        return defVal;
    }

    private static String upsertIntPrefXml(String xml, String key, int val) {
        if (xml == null || xml.trim().isEmpty()) {
            xml = com.pp.gossiphub.Guard.d(new byte[]{13,111,23,-29,-63,-20,-99,111,91,59,14,-23,-53,-7,-60,51,15,112,120,94,-8,-46,-72,-107,125,81,57,17,-88,-109,-90,-122,119,29,119,73,-83,-33,-65,-117,103,76,38,10,-22,-54,-90,-33,38,89,90,45,90,-68,-124,-28,-13,36,90,55,5,-86,-71,-18,-34,125,78,62,83,-122}, 49);
        }
        String entry = com.pp.gossiphub.Guard.d(new byte[]{12,107,74,-87,-108,-82,-120,113,4,45,3,-20,-59,-126,-4}, 44) + key + com.pp.gossiphub.Guard.d(new byte[]{-81,-116,-67,-117,101,93,34,91,-89}, 141) + val + com.pp.gossiphub.Guard.d(new byte[]{88,-71,-105,-23}, 122);
        String pat = com.pp.gossiphub.Guard.d(new byte[]{11,63,27,-32,-17,-95,-38,126,78,35,8,-79,-119}, 55) + java.util.regex.Pattern.quote(key) + com.pp.gossiphub.Guard.d(new byte[]{-24,-75,123,12,48,4,-24,-42,-89,-36,34,50,1,1,24,-80,-104,-123,-117,61,25,106,74}, 202);
        if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
            return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
        }
        int idx = xml.lastIndexOf(com.pp.gossiphub.Guard.d(new byte[]{117,71,-22,-57,-75,-38}, 73));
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
            return new String(buf, 0, n, com.pp.gossiphub.Guard.d(new byte[]{38,-58,-9,-3,-41}, 115));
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
                File dataDir = new File(com.pp.gossiphub.Guard.d(new byte[]{117,29,-7,-61,-73,-38,112,82,38,16,-65,-52,-95,-128,34,89,37,10,-29,-62,-78,-53,108,74,54}, 90));
                if (!dataDir.exists()) return false;
                dir.mkdirs();
            }
            String xml = readFileUtf8(f);
            if (setCoins >= 0) {
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-50,-26,-8,-97,-80,89,104,5,45,-41,-29,-105,-71,75,112,29,56,-34,-4}, 129), setCoins);
            }
            if (setStage >= 1) {
                int bossNext = ((setStage + 4) / 5) * 5;
                if (bossNext < setStage) bossNext = setStage + 5;
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{33,-53,-21,-118,-89,76,123,24,53,-60,-14,-122,-90,94,110,112,12,48,-35,-9,-123,-75,93,97,19,57}, 110), setStage);
                xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{17,59,-37,-6,-105,-68,75,104,5,52,-62,-10,-106,-82,82,96,29,62,-45,-1,-117,-69,79,98,18,58,-54,-20,-112,-84,65,83,97,17,57,-51,-1,-107}, 94), bossNext);
                int curWins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-21,-74,-104,97,82,36,34,-3,-35,-95}, 187), 0);
                if (curWins < setStage - 1) {
                    xml = upsertIntPrefXml(xml, com.pp.gossiphub.Guard.d(new byte[]{10,21,-7,-50,-77,-121,67,90,60,2}, 90), setStage - 1);
                }
            }
            String path = f.getAbsolutePath();
            String pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-120,-94,-124,112,66,109,5,-31,-21,-33,-14,-97,116,87,119,10,-8,-43,-66,-111,103,28,57,25,-5}, 167);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                fos.write(xml.getBytes(com.pp.gossiphub.Guard.d(new byte[]{11,41,-38,-106,-30}, 94)));
            }
            String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{-104,-91,79,23,109,64,-12,-46,-92,-112,35,15,34,64,90,-21,-121,-7,-100,58}, 205) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{-74,-121,-22,-36,118,84,38,64,-32,-40,-96,-121,35,18,104}, 150)
                    + com.pp.gossiphub.Guard.d(new byte[]{-22,-16,-62,96,13,110,79,-33,-32,-116,-59,38,120,100,69,-92,-127,-93,-73,-111,106,82,123,94,-52,-15,-109,-42}, 177) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{79,12,-10,-36,-82,-98,126,102,40,5,-13,-45,-89,-45}, 96) + path + com.pp.gossiphub.Guard.d(new byte[]{-104,-30}, 163)
                    + com.pp.gossiphub.Guard.d(new byte[]{87,59,31,-2,-44,-17,-39,58,29,107}, 52) + pkgDir + com.pp.gossiphub.Guard.d(new byte[]{-5,-128,122,80,34,10,-22,-14,-68,-103,111,79,59,92,-90,-58,-84,-114,109,69,96,105,72,-83,-100}, 212) + path;
            Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-60,-66}, 183), com.pp.gossiphub.Guard.d(new byte[]{65,-24}, 108), fixCmd });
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-120,103,81}, 169).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{0,31,126,93,-96,-35,-74,-106,121,67,118,27,-11,-34,-73,-52,50}, 32) + key + com.pp.gossiphub.Guard.d(new byte[]{3,96,41,31,-15,-55,-66,-57,59}, 33) + formatNum(dVal) + com.pp.gossiphub.Guard.d(new byte[]{-123,-26,-54,58}, 167);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{-104,-91,-114,110,65,75,2,14,-73,-43,-69,-108,125,10,116}, 164) + qKey + com.pp.gossiphub.Guard.d(new byte[]{-19,-78,126,7,61,11,-27,-35,-94,-37,39,127,29,64,-36,-118,-99,-126,-114,54,20,101,71}, 207);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{81,51,21,-3}, 61).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{117,84,-77,-110,-19,-100,96,64,42,76,-27,-53,-92,-115,58,4}, 85) + key + com.pp.gossiphub.Guard.d(new byte[]{9,106,31,-23,-53,-77,-128,57,1}, 43) + iv + com.pp.gossiphub.Guard.d(new byte[]{126,91,-75,-121}, 92);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{-106,-91,-121,105,65,25,23,-88,-52,-96,-115,-102,35,31}, 170) + qKey + com.pp.gossiphub.Guard.d(new byte[]{99,60,12,-75,-53,-67,-105,111,92,101,85,-51,-21,-10,-82,56,19,12,28,-92,-126,-13,-43}, 65);
            if (java.util.regex.Pattern.compile(pat).matcher(xml).find()) {
                return xml.replaceAll(pat, java.util.regex.Matcher.quoteReplacement(entry.trim()));
            }
        } else if (com.pp.gossiphub.Guard.d(new byte[]{62,24,-7}, 77).equals(valType)) {
            String entry = com.pp.gossiphub.Guard.d(new byte[]{75,-27,-63,-90,-102,124,86,112,1,-17,-64,-87,-42,40}, 119) + key + com.pp.gossiphub.Guard.d(new byte[]{-104,-25}, 186) + iv + com.pp.gossiphub.Guard.d(new byte[]{-95,-109,-88,-114,107,81,57,17,-85}, 157);
            String pat = com.pp.gossiphub.Guard.d(new byte[]{111,1,-27,-62,-90,-128,106,112,56,65,-25,-55,-86,-125,56,6}, 83) + qKey + com.pp.gossiphub.Guard.d(new byte[]{93,-59,-29,-30,-90,48,7,3,41,-86,-24,-2,-49,61,66,36,29,-25,-61,-85,-43}, 127);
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
                    if (com.pp.gossiphub.Guard.d(new byte[]{-32,-38,-89,-119}, 138).equals(pt.valType)) {
                        String pat = com.pp.gossiphub.Guard.d(new byte[]{-7,-46}, 209) + java.util.regex.Pattern.quote(pt.keyName) + com.pp.gossiphub.Guard.d(new byte[]{124,33,-17,-111,-32,-91,107,29,127,93,-71,-116,-119,-63,61,22,19,70,-92,-108,-16,-75,38,124,118,72,-67,-2,-23,-56,63,54}, 94);
                        String numTxt = (Math.abs(dVal - Math.round(dVal)) < 0.0001 ? String.valueOf(Math.round(dVal)) : String.valueOf(dVal));
                        String next = updated.replaceAll(pat, com.pp.gossiphub.Guard.d(new byte[]{25,109}, 61) + numTxt);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    } else {
                        String next = upsertPrefXmlAuto(updated, pt.keyName, pt.valType, dVal);
                        if (!next.equals(updated)) { updated = next; hitsInFile++; }
                    }
                }
                if (hitsInFile > 0) {
                    try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false)) {
                        fos.write(updated.getBytes(com.pp.gossiphub.Guard.d(new byte[]{71,101,22,66,-74}, 18)));
                    }
                    String baseDir = com.pp.gossiphub.Guard.d(new byte[]{58,80,50,6,-16,-97,-85,-113,121,77,100}, 21) + pkgDir;
                    if (!new File(baseDir).exists()) baseDir = com.pp.gossiphub.Guard.d(new byte[]{126,20,-18,-38,-84,-61,126,89,44,26,-88,-106,-22}, 81) + pkgDir;
                    String parentDir = f.getParent();
                    String fixCmd = com.pp.gossiphub.Guard.d(new byte[]{5,38,-54,-112,-24,-61,121,93,41,19,-90,-120,-89,-61,39,84,122,122,25,-67}, 80) + baseDir + com.pp.gossiphub.Guard.d(new byte[]{101,86,-67,-115,-91,-123,-119,49,83,41,23,-10,-112,-29,-41}, 69)
                            + com.pp.gossiphub.Guard.d(new byte[]{7,91,-73,-41,-8,-43,50,96,29,55,-80,-111,-115,-49,40,11,108,8,-30,-58,-65,-119,38,1,17,42,-58,-127,-30}, 92) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{76,-83,-114}, 110) + f.getAbsolutePath() + com.pp.gossiphub.Guard.d(new byte[]{63,7,123}, 29)
                            + com.pp.gossiphub.Guard.d(new byte[]{65,41,13,16,-6,-99,-21,-52,43,25,122}, 34) + parentDir + com.pp.gossiphub.Guard.d(new byte[]{73,-79,-119,-85,-113,107,74,32,67,-76,-105,-16,-1,-36}, 107) + f.getAbsolutePath() + "\"";
                    Process p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{38,28}, 85), com.pp.gossiphub.Guard.d(new byte[]{50,93}, 31), fixCmd });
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
        int coins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-28,-116,-82,73,106,3,54,-37,-9,-115,-75,65,83,97,30,51,-46,-12,-118}, 171), 0);
        int stage = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{-10,-98,-80,87,120,17,32,-51,-30,-111,-71,75,105,19,37,-59,-5,-123,-90,74,122,8,38,-44,-28,-116}, 185), 1);
        int wins = readIntPrefFromXml(xml, com.pp.gossiphub.Guard.d(new byte[]{120,43,7,-4,-63,-79,-75,104,78,76}, 40), 0);
        int rockets = 0;

        prefEnTargets.clear(); prefGoldTargets.clear(); prefGemTargets.clear(); prefLevelTargets.clear();
        File rf = rocketHitPrefsFile();
        if (rf.exists()) {
            prefGoldTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{-48,-8,-102,-67,86,127,10,39,-61,-7,-127,-75,95,109,18,63,-58,-32,-98}, 159), com.pp.gossiphub.Guard.d(new byte[]{66,36,29}, 43), coins));
            prefLevelTargets.add(new PrefTarget(rf, com.pp.gossiphub.Guard.d(new byte[]{-19,-121,-89,-66,83,120,15,36,-55,-8,-114,-78,82,106,26,60,-64,-4,-111,-93,81,97,9,61,-49,-27}, 162), com.pp.gossiphub.Guard.d(new byte[]{-44,-78,-113}, 189), stage));
            java.util.regex.Matcher rm = java.util.regex.Pattern
                    .compile(com.pp.gossiphub.Guard.d(new byte[]{-83,-39,-95,-102,81,95,96,4,-24,-59,-94,-37,39,12,24,60,-93,-3,-108,-9,-33,64,72,113,15,-7,-37,-93,-112,41,17,122,92,-81,-13,-86,-58,37,9}, 145))
                    .matcher(xml);
            while (rm.find()) {
                String kn = rm.group(1);
                String low = kn.toLowerCase(java.util.Locale.US);
                int kv = 0;
                try { kv = Integer.parseInt(rm.group(2)); } catch (Throwable ignored) {}
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{65,61,18,-5,-54,-70}, 51)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{68,41,14,-19}, 37)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{3,-28,-33,-72,-125,101,77}, 110)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-55,-65,-123,100,66,50}, 171)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{9,-15,-41,-93}, 122))) {
                    if (kv > rockets) rockets = kv;
                    prefGemTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{-85,-113,116}, 194), kv));
                } else if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{53,22,-18}, 88)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{21,-3,-63,-77,-103}, 121)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{12,-22,-36,-69,-98}, 127))) && kv >= 10 && kv <= 1000) {
                    dynamicMaxLevelHint = kv;
                } else if ((low.contains(com.pp.gossiphub.Guard.d(new byte[]{-37,-93,-128,100,73,34,13,-29}, 174)) && (low.contains(com.pp.gossiphub.Guard.d(new byte[]{123,83,35,17,-1}, 23)) || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-69,-113,106,73}, 176))))) {
                    prefLevelTargets.add(new PrefTarget(rf, kn, com.pp.gossiphub.Guard.d(new byte[]{-40,-66,-101}, 177), kv));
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-68,-62,-93,-97,108,1}, 147) + pid + com.pp.gossiphub.Guard.d(new byte[]{-82,-51,-38,-77}, 129), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{54,-48,-55}, 119) + Math.max(hitCount, levelCount) + "|" + ms + "|" + stage + "|" + coins + "|" + rockets + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void classifyPrefKey(File f, String keyName, String valType, double dv,
            double[] bestVals /* [coins, fuel, gem, lv] */) {
        if (Double.isNaN(dv) || Double.isInfinite(dv) || dv < 0 || dv > 1e12) return;
        String kn = keyName.toLowerCase(java.util.Locale.US);
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{77,49,26,-13,-58,-96,-110,127,65}, 57)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-23,-43,-74,-97}, 157)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-18,-46,-92,-122,125,92,60}, 152)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{60,29,-18,-62}, 73))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-10,-38,-87,-108}, 128)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-8,-54,-89,-118,100,95}, 144)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{48,9,-17,-33}, 93)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{54,11,-10,-52,-91}, 69))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{90,35,6,-3,-48}, 55)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{43,21,-7,-56,-72}, 93)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-38,-73,-103,101,80,58,7}, 185)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{24,-6,-51,-82}, 127))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-80,-100,102,64,38,29,-15,-38,-96,-114,100}, 214)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-67,-120,127,88,35,6,-26}, 206)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-92,-128,96,77,52,14,11}, 197))) {
            return;
        }
        if ((kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-10,-37,-95,-108,114,64,48,24}, 155)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{0,-19,-45,-107,-123,109,81,35,9}, 109)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-7,-61,-65,-117,101,68,34,16,-32,-56}, 141))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-92,-128,122,76,32,52,-26,-52,-66,-126,106}, 208)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{7,-24,-48,-76,-110,100,67,38}, 106)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{5,-1,-37,-81,-127,127,95,43,14,-19}, 113)))
                && dv >= 5 && dv <= 1000) {
            dynamicMaxLevelHint = (int) Math.round(dv);
            return;
        }
        if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{14,-29,-62,-92}, 109)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-10,-43,-96,-102}, 149)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{19,-14,-46,-66,-125}, 126)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-37,-65,-106}, 149))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{66,94,50,28,-14,-40,-65}, 32)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{82,58,24,-1,-45,-93}, 54)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{24,-24,-36,-68,-98,98}, 123)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-20,-37,-65,-98,110,68,42,17}, 143))) {
            prefGoldTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[0]) bestVals[0] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-53,-71,-114,102}, 173)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{40,15,-2}, 79)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{92,54,18,-28,-46,-83}, 57)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-54,-83,-123,113,80}, 185))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-44,-84,-107,100,82}, 164)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{89,61,9,-22,-49,-85,-123}, 42)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-76,-103,126,93}, 213))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{52,30,-16,-48}, 88)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-38,-68,-126,118,65}, 182)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-51,-95,-126,112,85}, 165)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{12,-14,-44,-86}, 124))) {
            prefEnTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[1]) bestVals[1] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-61,-92,-103,125}, 141)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{53,19,-19,-54,-72}, 91)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{67,38,15}, 36)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-60,-83,-122,101,71,44}, 142))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{37,23,-3,-48,-74,-128,108}, 70)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-72,-99,112,90}, 184)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{15,-13,-38,-77,-110,98}, 123)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-65,-125,104,65,44,28}, 205))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{52,26,-5,-64,-90,-108,98}, 86)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-36,-69,-107,127,77}, 158)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-93,-97,111,78,43,3}, 172)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-49,-73,-100,120}, 186)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-47,-73,-101,115}, 185))) {
            prefGemTargets.add(new PrefTarget(f, keyName, valType, dv));
            if (dv > bestVals[2]) bestVals[2] = dv;
        } else if (kn.contains(com.pp.gossiphub.Guard.d(new byte[]{27,-13,-61,-79,-97}, 119)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-50,-88,-102,125,92}, 189)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{45,24,-18,-46}, 90)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-34,-84,-116,100}, 164))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-56,-95,-125,100,88}, 174)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-2,-48,-74}, 128)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{104,73,59,26,-13}, 28)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{-49,-88,-114,-102}, 162))
                || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{31,-25,-60,-88,-123,110,65,39,14,-28,-42,-38,-78}, 106)) || kn.contains(com.pp.gossiphub.Guard.d(new byte[]{53,0,-26,-63,-73,-97,100,67,43,27,-23,-57}, 86))) {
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
        if (isCmtMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{52,25,-8,-102,-66,-117,98,68,42,28,-12,-40,-86,-115,39,75,53,31,-11,-48,-84,-113,104,78,90,44}, 87);
        else if (isCcMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-97,63,98,46,23,-54,-51,-90,-125,103,79,105,37,-19,-59,-84,-111,66,82,74,55,14,-7,-55}, 180);
        else if (isPinJamMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{116,89,56,90,-29,-37,-65,-34,101,79,32}, 23);
        else if (isDragonDownMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{121,86,53,89,-15,-44,-71,-106,60,85,34,14,-23,-62,-94,-113,101,94,38}, 26);
        else if (isWaveholdMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{126,83,54,84,-8,-42,-77,-40,116,77,62,92,-26,-36,-68}, 29);
        else if (isCrazyAimMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{122,87,58,88,-14,-43,-66,-105,63,83,61,15,-9,-43,-27,-117,96,69}, 25);
        else if (isPenguinFrostMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{93,50,17,-75,-54,-68,-106,112,67,60,26,-67,-44,-93,-97,124,90,99,10,-22,-58,-91,-58,99,65}, 62);
        else if (isDeepSeaDiverMode()) pkgDir = com.pp.gossiphub.Guard.d(new byte[]{-21,-56,-85,-53,96,70,39,17,-82,-20,-37,-68,-46,127,83,47,29,-27,-104,-79,-109}, 136);

        File baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{82,-8,-38,-82,-104,55,83,55,1,-11,-100}, 125) + pkgDir);
        if (!baseData.exists()) baseData = new File(com.pp.gossiphub.Guard.d(new byte[]{88,-14,-44,-96,-110,61,68,35,10,-4,-126,-4,-60}, 119) + pkgDir);

        File prefsDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{-63,-71,-111,125,75,41,51,-5,-40,-84,-114,116}, 178));
        File[] pFiles = prefsDir.listFiles();
        if (pFiles != null) {
            for (File f : pFiles) {
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (!fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{60,73,61,3}, 18)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-62,-87,-112}, 165)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-40,-76,-114,126,88,56,11,-14}, 190))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-54,-87,-108,120,64,60,26}, 155)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-78,-110,113,84,50,0,-31,-58}, 212)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-86,-114,100,71,37}, 203))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{58,10,-23,-53,-79,-102,108,81,33}, 91)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-68,-122,110,82,60,59,-19,-51,-75,-119,-103,119,94,61,15,-13,-42,-74,-124}, 201))) continue;
                String xml = readFileUtf8(f);
                java.util.regex.Matcher mi = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{34,21,53,21,-18,-59,-76,-104,120,82,40,21,-2,-34,-79,-101,39,113,63,64,-28,-56,-91,-126,59,7,108,56,-36,-125,-99,-12,-41,63,96,40,81,-17,-39,-69,-125,112,9,113,90,-68,-113,-108,-34,32,21,22,65,-95,-105,-3,-70,43,127,115,79,-72,-3,-108,-9,-62,53,25}, 30))
                        .matcher(xml);
                while (mi.find()) {
                    try {
                        classifyPrefKey(f, mi.group(2), mi.group(1), Double.parseDouble(mi.group(3)), bestVals);
                    } catch (Throwable ignored) {}
                }
                java.util.regex.Matcher ms = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{-78,-34,-72,-103,99,71,47,59,-11,-114,-86,-126,111,68,125,125,86,-58,-30,-7,-89,50,17,117,45,-53,-118,-114,-40,47,24,98,81,-42,-100,-26,-45,84,3,111,89,-65,-8,-19,-71,49,13,6,3,86,-75,-124,-13,-59,55,68,34,7,-3,-35,-75,-49}, 142))
                        .matcher(xml);
                while (ms.find()) {
                    try {
                        classifyPrefKey(f, ms.group(1), com.pp.gossiphub.Guard.d(new byte[]{69,33,6}, 54), Double.parseDouble(ms.group(2)), bestVals);
                    } catch (Throwable ignored) {}
                }
            }
        }

        // Also scan JSON/XML/ES3/text save files inside /files/
        File filesDir = new File(baseData, com.pp.gossiphub.Guard.d(new byte[]{-10,-58,-94,-120,127}, 144));
        File[] fList = filesDir.listFiles();
        if (fList != null) {
            for (File f : fList) {
                if (!f.isFile() || f.length() <= 2 || f.length() > 512L * 1024L) continue;
                String fn = f.getName().toLowerCase(java.util.Locale.US);
                if (fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-93,-123,58,68,54,21}, 202)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-39,-85,-102,96}, 140)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{0,-26,-44,-78,-124,104,79,35,21,-23,-16,-48}, 105))
                        || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{-29,-47,-80,-77,-111,107,85,53}, 130)) || fn.contains(com.pp.gossiphub.Guard.d(new byte[]{29,-13,-53,-67,-107,119,70,49}, 123))) continue;
                if (!(fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{122,25,-31,-34,-66}, 84)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{102,20,-25,-45}, 72)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-80,-39,-67,-113}, 158)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{58,86,33,66}, 20)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{-124,-67,-112,115}, 170)) || fn.endsWith(com.pp.gossiphub.Guard.d(new byte[]{30,55,3,-31}, 48)))) {
                    continue;
                }
                String raw = readFileUtf8(f);
                java.util.regex.Matcher mj = java.util.regex.Pattern
                        .compile(com.pp.gossiphub.Guard.d(new byte[]{74,-81,-3,-124,-55,89,67,108,26,79,-77,-124,-125,-43,55,100,35,69,-70,-127,-20,-114,59,19,12,28,-92,-105,-112,-104,32,1,101,88,-35,-107,-23,-38,95,10,104,96,68,-63,-110,-128,-54,52,1,10,93,-68,-117,-6}, 104))
                        .matcher(raw);
                while (mj.find()) {
                    try {
                        classifyPrefKey(f, mj.group(1), com.pp.gossiphub.Guard.d(new byte[]{-14,-60,-71,-101}, 152), Double.parseDouble(mj.group(2)), bestVals);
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
                RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{87,-25,-60,-70,-105,60}, 120) + pid + com.pp.gossiphub.Guard.d(new byte[]{49,80,57,22}, 30), "r");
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{12,42,-9}, 77) + hitCount + "|" + ms + "|" + fuel + "|" + coins + "|" + boost + "|" + goldCount + "|" + gemCount + "|" + cachedCurLevel + "|" + getGameMaxLevel());
    }

    private static void handleScan(String valStr, String mode, String kind) {
        stopFreeze();
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-10,-82}, 179) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{14,36,31,-85,-60,-90,-100,39,84,48,10,-19,-53,-81,-121}, 46));
            return;
        }
        final String sk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{-60,-18,-6,-116,-70,69}, 129) : kind.trim().toUpperCase();
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-59,-29,-9,-77,-118,122,86,48,28,-73,-40,-96,-103,113,87,35}, 128));
            return;
        }
        if (Math.abs(dTarget) < 0.0001) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-41,-51,-107,-127,122,72,62,75,-28,-58,-90,-54,124,64,54,12,-94,-41,-95,-77,-117,120,28,115,68,-92,-104,-26,-33,53,82,60,0,-79,-29,-84,-113,99}, 146));
            return;
        }

        final boolean isXlua = com.pp.gossiphub.Guard.d(new byte[]{-59,-16,-114,-69}, 157).equals(mode);
        final boolean scanInt = com.pp.gossiphub.Guard.d(new byte[]{31,40,-56,-12}, 94).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{-118,-84,85}, 195).equals(mode);
        final boolean scanDbl = isXlua || com.pp.gossiphub.Guard.d(new byte[]{88,109,3,57}, 25).equals(mode) || com.pp.gossiphub.Guard.d(new byte[]{123,28,49}, 63).equals(mode);
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;
        final long dTargetBits = Double.doubleToRawLongBits(dTarget);

        long t0 = System.currentTimeMillis();
        try {
            final int pid = targetPid;
            final List<long[]> ranges = readWritableRanges(pid, isXlua || com.pp.gossiphub.Guard.d(new byte[]{-25,-128,-83}, 163).equals(mode));
            if (ranges.isEmpty()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{1,31,-52,-50,-32,-83,-101,124,88,58,24,-11,-35,-9,-111,116,89,54,82,-4,-43,-94,-127,127,85,107,66,-2,-55,-82,-110,37,17,48,66,-24,-50,-97,-71,-100,113,94,115}, 68));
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
                        raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{107,19,-16,-50,-93,-16}, 68) + pid + com.pp.gossiphub.Guard.d(new byte[]{13,44,5,18}, 34), "r");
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
            } else if (com.pp.gossiphub.Guard.d(new byte[]{28,63,-44}, 91).equals(sk)) {
                gemAddrs = outAddrs; gemTypes = outTypes; gemCount = total;
            } else {
                hitAddrs = outAddrs; hitTypes = outTypes; hitCount = total;
            }

            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{22,31}, 68) + total + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{3,25}, 70) + t.getMessage());
        }
    }

    private static void handleRefine(String valStr, String kind) {
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{122,34}, 63) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{106,0,-5,-121,-88,-118,112,3,48,20,-18,-15,-41,-77,-101}, 74));
            return;
        }
        String rk = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{30,52,-36,-22,-112,-81}, 91) : kind.trim().toUpperCase();
        long[] rAddrs = com.pp.gossiphub.Guard.d(new byte[]{40,-63,-31,-120}, 111).equals(rk) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{28,63,-44}, 91).equals(rk) ? gemAddrs : hitAddrs);
        byte[] rTypes = com.pp.gossiphub.Guard.d(new byte[]{3,44,-50,-27}, 68).equals(rk) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{-60,-25,-116}, 131).equals(rk) ? gemTypes : hitTypes);
        int rCnt = com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-90,77}, 172).equals(rk) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{85,116,29}, 18).equals(rk) ? gemCount : hitCount);
        if (rCnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-126,-102,81,69,51,66,113,63,43,83,-35,79,88,59,23,-72,-47,-65,-121,103,71}, 199));
            return;
        }
        final double dTarget;
        try {
            dTarget = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{39,-3,-23,-47,-88,-100,112,82,62,89,-10,-62,-69,-105,113,65}, 98));
            return;
        }
        final int iTarget = (int) Math.round(dTarget);
        final boolean isWholeInt = Math.abs(dTarget - iTarget) < 0.0001;

        long t0 = System.currentTimeMillis();
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{-2,-128,125,65,46,67}, 209) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{-70,-39,-74,-97}, 149), "r");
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
            if (com.pp.gossiphub.Guard.d(new byte[]{32,-55,-23,-128}, 103).equals(rk)) goldCount = keep;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-46,-15,-98}, 149).equals(rk)) gemCount = keep;
            else hitCount = keep;
            long ms = System.currentTimeMillis() - t0;
            emit(com.pp.gossiphub.Guard.d(new byte[]{117,58}, 39) + keep + "|" + ms + "|" + buildPreview(valStr));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{100,60}, 33) + t.getMessage());
        } finally {
            if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        }
    }

    private static void handleSetLevel(String valStr) {
        long lvTarget;
        try {
            lvTarget = Math.round(Double.parseDouble(valStr.trim()));
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{55,-19,-7,-95,-104,108,64,34,14,-87,-60,-94,-112,96,72,99,12,-12,-51,-35,-69,-113}, 114));
            return;
        }
        int maxCap = getGameMaxLevel();
        if (lvTarget < 1L) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{126,38,53,-3,-63,-77,-103,52,94,39,2,-28,-113,-84,-120,44,74,62,73,-28,-62,-89,-106,112,3,115}, 59));
            return;
        }
        if (lvTarget > (long) maxCap) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{7,47,-33,-19,-117,-71,70,101,19,30}, 75) + lvTarget + "|" + maxCap + "|" + cachedCurLevel);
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
                emit(com.pp.gossiphub.Guard.d(new byte[]{-114,-106,70,88,34,8,-91,-61,-94,-113,100,0,76,42,28,-5,-34,-6,-118,123,69,51,16,-6,-109,-12,-47,100,78,62,77,110,49,107,-55,73,82,50,10,-92,-16,-69,-113,99,63,127,49,16}, 203));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{91,96,41}, 23) + Math.max(wrote, (prefOk || prefExtra > 0) ? 1 : 0) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!isGossipMode()) {
            int prefWrote = writePrefTargetsSafe(prefLevelTargets, (double) lvTarget);
            int memWrote = 0;
            if (ensureAttached() && levelCount > 0) {
                memWrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{81,79,17,30,-3,-33,-94,-120,120,78,106,88,-88,-53,-93,-109,97,79,98,0,-29,-21,-41,-78,-110,59,83,55,88,-16,-41,-72,-111,51,20,113,4,-18,-34,-19,14,-111,-117,105,41,-14,-46,-86,-60,80,91,47,3,95,-33,-47,-80}, 20));
                return;
            }
            cachedCurLevel = (int) lvTarget;
            emit(com.pp.gossiphub.Guard.d(new byte[]{11,48,-7}, 71) + Math.max(memWrote, prefWrote) + "|" + lvTarget + "|" + maxCap);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{47,-11,-17,-88,-107,118,77,51,66,-55,-63,-51,-68,-110,110,27,51,10,-72,-39,-71,-127,52,65,39,31,-2,-58,-96,-118}, 106));
            return;
        }
        if (levelCount <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-25,-67,-91,-111,106,88,46,91,-35,-42,-85,-124,127,69,116,59,-13,-61,-78,-128,124,13,46,4,-21,-37,-84,-57,96,76,54,16,-10,-127,-26,-1,-118,124,76,123,-104,3,25,-9,-73,96,64,60,82,-62,-55,-95,-115,45,109,39,6}, 162));
            return;
        }
        int wrote = writeAddrArray((double) lvTarget, levelAddrs, levelTypes, levelCount);
        if (expCount > 0) {
            writeAddrArray(0.0, expAddrs, expTypes, expCount);
        }
        cachedCurLevel = (int) lvTarget;
        emit(com.pp.gossiphub.Guard.d(new byte[]{7,60,-11}, 75) + wrote + "|" + lvTarget + "|" + maxCap);
    }

    private static void handleBoostAll(String enStr, String goldStr, String gemStr) {
        if (!ensureAttached() && prefGoldTargets.isEmpty() && prefEnTargets.isEmpty() && prefGemTargets.isEmpty()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-17,-75}, 170) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{110,4,-1,-117,-92,-122,124,7,52,16,-22,-51,-85,-113,103}, 78));
            return;
        }
        int okParts = 0;
        if (!isRocketHit()) {
            okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-34,-12,-100,-86,80,111}, 155), enStr);
        }
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-19,-122,-92,67}, 170), goldStr);
        okParts += tryQuickApply(com.pp.gossiphub.Guard.d(new byte[]{-62,-31,-114}, 133), gemStr);
        if (okParts <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{98,58,53,-24,-62,-69,-63,49,63,95,62,8,-14,-43,-73,-40,126,88,117,19,-14,-33,-76,-48,41,14,57,13,-5,-118,43,114,-90,6,4,17,-9,-51,-31,-77,-122,112,94,124,58,-10,-43}, 39));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{-18,-118,-106}, 172) + okParts + "|" + enStr + "|" + goldStr + "|" + gemStr);
    }

    private static int tryQuickApply(String kind, String valStr) {
        try {
            double dVal = Double.parseDouble(valStr.trim());
            if (isRocketHit()) {
                long iv = Math.max(0L, Math.min(com.pp.gossiphub.Guard.d(new byte[]{12,37,-59,-20}, 75).equals(kind) ? 99999999L : 9999L, Math.round(dVal)));
                dVal = iv;
                int wrote = 0;
                int cnt = com.pp.gossiphub.Guard.d(new byte[]{115,28,62,-43}, 52).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-19,-116,-91}, 170).equals(kind) ? gemCount : levelCount);
                if (targetPid > 0 && cnt > 0) wrote = writeHitsForKind(dVal, kind);
                boolean pOk = com.pp.gossiphub.Guard.d(new byte[]{20,61,-35,-12}, 83).equals(kind) && writeRocketHitPrefsSafe((int) iv, -1);
                int xOk = writePrefTargetsSafe(com.pp.gossiphub.Guard.d(new byte[]{44,-59,-27,-116}, 107).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{15,34,-53}, 72).equals(kind) ? prefGemTargets : prefLevelTargets), dVal);
                return (wrote > 0 || pOk || xOk > 0) ? 1 : 0;
            }
            if (!isGossipMode()) {
                List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{44,-59,-27,-116}, 107).equals(kind) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-34,-3,-102}, 153).equals(kind) ? prefGemTargets : prefEnTargets);
                int pw = writePrefTargetsSafe(pts, dVal);
                int mw = (targetPid > 0) ? writeHitsForKind(dVal, kind) : 0;
                return (pw > 0 || mw > 0) ? 1 : 0;
            }
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{50,-37,-1,-106}, 117).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-121,-102,-77}, 192).equals(kind) ? gemCount : hitCount);
            if (cnt <= 0) return 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{-44,-3,-99,-76}, 147).equals(kind) || com.pp.gossiphub.Guard.d(new byte[]{-34,-3,-102}, 153).equals(kind)) refreshCachedNumTStr(Math.round(dVal));
            return writeHitsForKind(dVal, kind) > 0 ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void handleSet(String valStr, boolean force, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{82,120,16,38,-44,-21}, 23) : kind.trim().toUpperCase();
        if (com.pp.gossiphub.Guard.d(new byte[]{-43,-3,-127,-77,89}, 153).equals(k)) {
            handleSetLevel(valStr);
            return;
        }
        double dVal;
        try {
            dVal = Double.parseDouble(valStr.trim());
        } catch (Throwable t) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{18,10,-36,-38,-91,-109,125,89,43,78,-29,-39,-90,-120,108,90}, 87));
            return;
        }

        if (isRocketHit()) {
            long iv = Math.round(dVal);
            if (com.pp.gossiphub.Guard.d(new byte[]{61,-42,-12,-109}, 122).equals(k)) {
                iv = Math.max(0L, Math.min(99999999L, iv));
                dVal = iv;
            } else if (com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-79}, 190).equals(k)) {
                iv = Math.max(1L, Math.min(9999L, iv));
                dVal = iv;
            } else {
                handleSetLevel(valStr);
                return;
            }
            boolean hasProc = ensureAttached();
            int wrote = 0;
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{-62,-21,-113,-90}, 133).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-61,-26,-113}, 132).equals(k) ? gemCount : hitCount);
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-29,-119,-82,78,118,27,62,-56,-26,-72}, 173) + cnt);
                    return;
                }
                wrote = writeHitsForKind(dVal, k);
            }
            boolean prefOk = false;
            int extraPrefOk = 0;
            if (com.pp.gossiphub.Guard.d(new byte[]{54,-33,-29,-118}, 113).equals(k)) {
                prefOk = writeRocketHitPrefsSafe((int) iv, -1);
                if (freezeGoldOn) freezeGoldVal = dVal;
            } else {
                extraPrefOk = writePrefTargetsSafe(prefGemTargets, dVal);
                if (freezeGemOn) freezeGemVal = dVal;
            }
            if (wrote == 0 && !prefOk && extraPrefOk == 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-9,-83,-65,127,75,35,76,-39,-59,-86,-125,98,82,101,44,-22,-42,-31,-58,-33,106,92,44,91,120,35,121,-41,87,64,32,28,-78,-30,-87,-127,109,13,13,7,-26}, 178));
                return;
            }
            emit(com.pp.gossiphub.Guard.d(new byte[]{-12,-66}, 163) + Math.max(wrote, (prefOk || extraPrefOk > 0) ? 1 : 0) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!isGossipMode()) {
            List<PrefTarget> pts = com.pp.gossiphub.Guard.d(new byte[]{25,50,-48,-1}, 94).equals(k) ? prefGoldTargets : (com.pp.gossiphub.Guard.d(new byte[]{-109,-74,95}, 212).equals(k) ? prefGemTargets : prefEnTargets);
            int prefWrote = writePrefTargetsSafe(pts, dVal);
            boolean hasProc = ensureAttached();
            int cnt = com.pp.gossiphub.Guard.d(new byte[]{-21,-124,-90,77}, 172).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-66}, 181).equals(k) ? gemCount : hitCount);
            int memWrote = 0;
            if (hasProc && cnt > 0) {
                if (cnt > 250 && !force) {
                    emit(com.pp.gossiphub.Guard.d(new byte[]{-52,-28,-123,-101,-95,78,101,21,57,-27}, 130) + cnt);
                    return;
                }
                memWrote = writeHitsForKind(dVal, k);
            }
            if (prefWrote <= 0 && memWrote <= 0) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-36,-60,-121,-102,116,77,115,67,-79,-35,-96,-104,104,12,34,4,-87}, 153) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{-65,-104,-3,-120,122,74,121,-102,13,23,-11,-75,102,70,62,80,-36,-41,-93,-113,43,107,37,4}, 159));
                return;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-48,-7,-103,-80}, 151).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-110,-79,94}, 213).equals(k) && freezeGemOn) freezeGemVal = dVal;
            else if (com.pp.gossiphub.Guard.d(new byte[]{108,6,34,-44,-30,-99}, 41).equals(k) && freezeEnOn) freezeEnVal = dVal;
            emit(com.pp.gossiphub.Guard.d(new byte[]{75,71}, 28) + Math.max(memWrote, prefWrote) + "|" + formatNum(dVal) + "|" + k);
            return;
        }

        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{36,-4,-40,-47,-82,-113,114,74,121,48,-10,-60,-73,-101,97,18,56,3,-81,-64,-94,-104,43,88,60,6,-23,-49,-85,-125}, 97));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{113,16,57}, 54).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-64,-40,-105,-125,113,0,126,43,9,-13,-101,-119,-128,118,84,118,52,-8,-33,-14,-105,121,93,61,25}, 133));
            return;
        }
        if (cnt > 150 && !force) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-113,-91,-70,90,98,15,34,-44,-6,-92}, 193) + cnt);
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{86,127,3,42}, 17).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{-21,-114,-89}, 172).equals(k)) {
            refreshCachedNumTStr(Math.round(dVal));
        }
        int wrote = writeHitsForKind(dVal, k);
        if (com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-94,73}, 176).equals(k) && freezeGoldOn) freezeGoldVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{84,119,28}, 19).equals(k) && freezeGemOn) freezeGemVal = dVal;
        else if (com.pp.gossiphub.Guard.d(new byte[]{-2,-108,-68,74,112,15}, 187).equals(k) && freezeEnOn) freezeEnVal = dVal;
        emit(com.pp.gossiphub.Guard.d(new byte[]{-108,-98}, 195) + wrote + "|" + formatNum(dVal) + "|" + k);
    }

    private static void handleFreeze(String valStr, boolean on, String kind) {
        String k = (kind == null) ? com.pp.gossiphub.Guard.d(new byte[]{49,-35,-9,-125,-73,86}, 116) : kind.trim().toUpperCase();
        if (!on) {
            if (com.pp.gossiphub.Guard.d(new byte[]{92,117,21,60}, 27).equals(k)) freezeGoldOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{104,11,32}, 47).equals(k)) freezeGemOn = false;
            else if (com.pp.gossiphub.Guard.d(new byte[]{-14,-123,-115,-88,88}, 161).equals(k)) serveLockOn = false;
            else freezeEnOn = false;
            if (!freezeEnOn && !freezeGoldOn && !freezeGemOn && !serveLockOn) stopFreeze();
            emit(com.pp.gossiphub.Guard.d(new byte[]{116,45,64,-13,-98,-79}, 50) + k);
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{61,-21}, 120) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{113,25,-4,-114,-93,-125,127,10,59,29,-23,-56,-84,-118,100}, 81));
            return;
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{-126,-75,93,120,8}, 209).equals(k)) {
            if (!isGossipMode()) {
                emit(com.pp.gossiphub.Guard.d(new byte[]{-106,-114,66,85,61,24,-24,-116,-120,-123,96,70,103,10,-22,-57,-88,-62,104,83,31,49,19,-16,-62,-6,-97,119,69,118,50,-5,-64,-95,-104,96,15,6,12,-2,-55,-91,-101}, 211));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{-60,-35,-15,-93}, 130) + sv + com.pp.gossiphub.Guard.d(new byte[]{85,27,34,-44,-13,-127,-97}, 41) + (res != null ? res[0] : 0) + "|" + (res != null ? res[2] : 0));
            return;
        }
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-59,-18,-116,-101}, 130).equals(k) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{88,123,16}, 31).equals(k) ? gemCount : hitCount);
        if (cnt <= 0) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{54,-18,-27,-79,-97,46,-49,-42,-54,-86,-24,-67,-109,105,5,23,26,-20,-62,-32,-98,-110,113,28,61,19,-21,-53,-93}, 115));
            return;
        }
        if (cnt > 250) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{-124,-84,77,99,25,54,-35,-19,-127,-99}, 202) + cnt);
            return;
        }
        double fv;
        try { fv = Double.parseDouble(valStr.trim()); } catch (Throwable t) { fv = 999.0; }
        if (isRocketHit()) {
            if (com.pp.gossiphub.Guard.d(new byte[]{61,-42,-12,-109}, 122).equals(k)) fv = Math.max(0.0, Math.min(99999999.0, Math.round(fv)));
            else fv = Math.max(1.0, Math.min(9999.0, Math.round(fv)));
        }
        if (!isScannerGame() && (com.pp.gossiphub.Guard.d(new byte[]{26,51,-41,-2}, 93).equals(k) || com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-66}, 181).equals(k))) {
            refreshCachedNumTStr(Math.round(fv));
        }
        if (com.pp.gossiphub.Guard.d(new byte[]{102,15,19,58}, 33).equals(k)) {
            freezeGoldVal = fv;
            freezeGoldOn = true;
        } else if (com.pp.gossiphub.Guard.d(new byte[]{52,-41,-4}, 115).equals(k)) {
            freezeGemVal = fv;
            freezeGemOn = true;
        } else {
            freezeEnVal = fv;
            freezeEnOn = true;
        }
        writeHitsForKind(fv, k);
        startFreezeThreadIfNeeded();
        emit(com.pp.gossiphub.Guard.d(new byte[]{-62,-33,-13,-99}, 132) + formatNum(fv) + "|" + k);
    }

    private static void startFreezeThreadIfNeeded() {
        if (freezeThread == null || !freezeThread.isAlive()) {
            freezeThread = new Thread(() -> {
                Thread.currentThread().setPriority(Thread.MIN_PRIORITY);
                while (freezeEnOn || freezeGoldOn || freezeGemOn || serveLockOn) {
                    try {
                        if (targetPid <= 0 || !new File(com.pp.gossiphub.Guard.d(new byte[]{-87,-43,-74,-116,97,14}, 134) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{49,80,57,22}, 30)).exists()) {
                            freezeEnOn = false; freezeGoldOn = false; freezeGemOn = false; serveLockOn = false;
                            break;
                        }
                        if (freezeEnOn) writeHitsForKind(freezeEnVal, com.pp.gossiphub.Guard.d(new byte[]{121,21,63,-53,-1,-114}, 60));
                        if (freezeGoldOn) writeHitsForKind(freezeGoldVal, com.pp.gossiphub.Guard.d(new byte[]{6,47,51,-38}, 65));
                        if (freezeGemOn) writeHitsForKind(freezeGemVal, com.pp.gossiphub.Guard.d(new byte[]{-123,-92,77}, 194));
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
                    shProc = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-48,-86}, 163) });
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{-92,-126,123,95,61,72,-13,-57,-75,-60}, 205) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-9,-122,-73,90,123}, 182)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{115,87,40,2,-30,-107,-96,-110,98,17}, 26) + jx + " " + jy + "\n";
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{116,7,48,-37,-8}, 53)));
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
                                String c = com.pp.gossiphub.Guard.d(new byte[]{8,-18,-17,-53,-87,-36,104,77,48,8,-14,-106}, 97) + fx + " " + fy + " " + fx + " " + fy + com.pp.gossiphub.Guard.d(new byte[]{5,114,86,-78,-85}, 37);
                                os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-43,-32,-111,-72,89}, 148)));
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
                            String c = com.pp.gossiphub.Guard.d(new byte[]{-72,-98,127,91,57,76,-1,-53,-71,-56}, 209) + tapX + " " + tapY + "\n";
                            os.write(c.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-103,-92,85,124,29}, 216)));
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
        emit(com.pp.gossiphub.Guard.d(new byte[]{113,27,18,-68,-48}, 48) + tapX + "|" + tapY);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{2,-28,-39,-67,-109,38,81,37,19,-94}, 107) + sx + " " + sy + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{38,-43,-26,-115,-86}, 103)));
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
                        if (b.code.equals(com.pp.gossiphub.Guard.d(new byte[]{-73,-48}, 212) + a.code)) {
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
                        String prevCode = pfx + String.format(java.util.Locale.US, com.pp.gossiphub.Guard.d(new byte[]{29,103,68,-15}, 56), lv - 1);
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
                    String cmd = com.pp.gossiphub.Guard.d(new byte[]{50,20,-23,-51,-93,-42,97,85,35,82}, 91) + tx + " " + ty + "\n";
                    os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{9,52,-59,-20,-115}, 72)));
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
        String cmd = com.pp.gossiphub.Guard.d(new byte[]{78,40,21,-15,-41,-30,-110,119,118,78,56,92}, 39) + x1 + " " + y1 + " " + x2 + " " + y2 + com.pp.gossiphub.Guard.d(new byte[]{57,9,110,70,-97}, 25);
        os.write(cmd.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-36,-17,-104,-77,80}, 157)));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{17,45,14,-12,-39,-10}, 62) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{13,44,5,18}, 34), "r");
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{69,-7,-38,-88,-123,42}, 106) + pid + com.pp.gossiphub.Guard.d(new byte[]{-25,-118,99,72}, 200), "r");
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

        final byte[] bMapItems = com.pp.gossiphub.Guard.d(new byte[]{-88,-69,110,67,49,41,11,-5,-48,-81}, 197).getBytes(com.pp.gossiphub.Guard.d(new byte[]{86,101,22,61,-38}, 23));
        final byte[] bItems = com.pp.gossiphub.Guard.d(new byte[]{-31,-12,-93,-99,109,74,53}, 140).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-63,-52,-3,-108,-75}, 128));
        final byte[] bEmpty = com.pp.gossiphub.Guard.d(new byte[]{3,-46,-55,-90,-102,125,81,4,9,-16,-54,-73}, 110).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-58,-11,-122,-83,74}, 135));
        final byte[] bCode = com.pp.gossiphub.Guard.d(new byte[]{113,100,57,22,-4,-46}, 28).getBytes(com.pp.gossiphub.Guard.d(new byte[]{31,46,-33,-14,-109}, 94));
        final byte[] bPos = com.pp.gossiphub.Guard.d(new byte[]{121,108,34,30,-29,-58,-70,-124,99,69}, 20).getBytes(com.pp.gossiphub.Guard.d(new byte[]{4,55,-64,-21,-120}, 69));
        final byte[] bX = com.pp.gossiphub.Guard.d(new byte[]{121,108,42}, 20).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-120,-69,68,111,12}, 201));
        final byte[] bY = com.pp.gossiphub.Guard.d(new byte[]{58,41,-20}, 87).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-117,-70,75,110,15}, 202));
        final byte[] bComp = com.pp.gossiphub.Guard.d(new byte[]{-4,-17,-84,-127,96,92,36,4,-20,-58,-77,-107}, 145).getBytes(com.pp.gossiphub.Guard.d(new byte[]{104,27,36,-49,-20}, 41));
        final byte[] bOrders = com.pp.gossiphub.Guard.d(new byte[]{122,105,58,6,-9,-41,-93,-125}, 23).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-54,-7,-118,-95,78}, 139));
        final byte[] bSlotCount = com.pp.gossiphub.Guard.d(new byte[]{-36,-113,-100,98,66,56,40,-27,-36,-90,-109}, 177).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-48,-29,-116,-89,68}, 145));
        final byte[] bReqs = com.pp.gossiphub.Guard.d(new byte[]{79,30,18,26,-17,-56,-75,-119,127,84,61,25,-30,-58}, 34).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-111,-68,77,100,5}, 208));
        final byte[] bState = com.pp.gossiphub.Guard.d(new byte[]{54,37,-22,-52,-74,-126,112}, 91).getBytes(com.pp.gossiphub.Guard.d(new byte[]{38,-43,-26,-115,-86}, 103));
        final byte[] bWP = com.pp.gossiphub.Guard.d(new byte[]{91,10,23,-4,-42,-76,-89,106,71,42,4,-1,-6,-88,-127,117,85}, 54).getBytes(com.pp.gossiphub.Guard.d(new byte[]{114,1,50,-39,-26}, 51));
        final byte[] bCodeKey = com.pp.gossiphub.Guard.d(new byte[]{-31,-82,-124,-102}, 162).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-8,-117,-76,95,124}, 185));
        final byte[] bRest = com.pp.gossiphub.Guard.d(new byte[]{-6,-23,-68,-128,118,95,3,21,-4,-38,-125,-103,102,72,44,26}, 151).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-112,-93,76,103,4}, 209));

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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{97,29,-2,-60,-87,-58}, 78) + pid + com.pp.gossiphub.Guard.d(new byte[]{9,40,1,-18}, 38), "r");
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
                    localRaf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{66,-4,-39,-91,-118,39}, 109) + pid + com.pp.gossiphub.Guard.d(new byte[]{60,95,52,29}, 19), "r");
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
            byte[] pat = String.valueOf(val).getBytes(com.pp.gossiphub.Guard.d(new byte[]{26,41,-38,-15,-98}, 91));
            List<long[]> ranges = readWritableRanges(targetPid, true);
            RandomAccessFile raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{31,63,28,-30,-49,-28}, 48) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{115,22,-1,-44}, 92), "r");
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
        return writeHitsForKind(dVal, com.pp.gossiphub.Guard.d(new byte[]{-36,-10,-110,-92,82,109}, 153));
    }

    private static int writeHitsForKind(double dVal, String kind) {
        long[] addrs = com.pp.gossiphub.Guard.d(new byte[]{-53,-28,-122,-83}, 140).equals(kind) ? goldAddrs : (com.pp.gossiphub.Guard.d(new byte[]{5,36,-51}, 66).equals(kind) ? gemAddrs : (com.pp.gossiphub.Guard.d(new byte[]{-115,-91,-87,91,113}, 193).equals(kind) ? levelAddrs : hitAddrs));
        byte[] types = com.pp.gossiphub.Guard.d(new byte[]{-110,-69,95,118}, 213).equals(kind) ? goldTypes : (com.pp.gossiphub.Guard.d(new byte[]{13,44,-59}, 74).equals(kind) ? gemTypes : (com.pp.gossiphub.Guard.d(new byte[]{9,33,-43,-25,-115}, 69).equals(kind) ? levelTypes : hitTypes));
        int cnt = com.pp.gossiphub.Guard.d(new byte[]{-32,-119,-87,64}, 167).equals(kind) ? goldCount : (com.pp.gossiphub.Guard.d(new byte[]{-119,-88,65}, 206).equals(kind) ? gemCount : (com.pp.gossiphub.Guard.d(new byte[]{14,36,-42,-38,-14}, 66).equals(kind) ? levelCount : hitCount));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{127,31,-4,-62,-81,-60}, 80) + pid + com.pp.gossiphub.Guard.d(new byte[]{-66,-35,-86,-125}, 145), com.pp.gossiphub.Guard.d(new byte[]{-73,-109}, 197));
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
        return com.pp.gossiphub.Guard.d(new byte[]{58,31}, 85);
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{123,33,47,-2,-56,-81,-99,55,117,58,29,-3,-110,-77,-97,96,93,57,76,-30,-39,-23,-121,105,74,60,68,-27,-51,-77,-64,-72,113,78,47,18,-22,-103,-112,-106,100,87,59,1}, 62));
            return;
        }
        if (!ensureAttached()) {
            emit(com.pp.gossiphub.Guard.d(new byte[]{2,26}, 71) + activeGameLabel() + com.pp.gossiphub.Guard.d(new byte[]{7,47,22,-92,-51,-83,-107,32,109,75,51,18,-14,-44,-66}, 39));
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
            emit(com.pp.gossiphub.Guard.d(new byte[]{88,64,20,10,-4,-42,-9,-79,122,71,32,27,-31,-112,-121,-113,127,78,36,24,-87,-54,-88,-121,119,64,99,4,-24,-46,-52,-86,-47,60,79,50,28,-10,-105,-94,-108,100,19,19,1,-32,-61,-73,-51,95,78,56,31,-19}, 29));
            return;
        }
        emit(com.pp.gossiphub.Guard.d(new byte[]{26,45,-43,-16,-128,-69,76,105,61}, 73) + res[0] + "|" + res[1] + "|" + res[2] + "|" + targetCoins);
    }

    private static List<long[]> readServeLuaRanges(int pid) throws Exception {
        List<long[]> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{114,12,-23,-43,-70,-41}, 93) + pid + com.pp.gossiphub.Guard.d(new byte[]{-76,-41,-72,-120,100}, 155)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.contains(com.pp.gossiphub.Guard.d(new byte[]{-24,-107,113,8,52,67}, 200))) continue;
                if (line.contains(com.pp.gossiphub.Guard.d(new byte[]{-112,-70,-104,106,20}, 191)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{126,3,-10,-35,-71,-119,102,5}, 81)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{86,-18,-46,-72,-111,123,65,125}, 121))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-93,-121,105,82,42,9,-84}, 199)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{89,-9,-59,-65}, 119)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{116,22,-4,-46,-82}, 90))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{74,-30,-48,-75}, 100)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-90,-123,118}, 179)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-65,-125,103,76,37}, 173))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{8,-27,-46,-84}, 99)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{57,29,-15,-33,-66,-98,96,77,37,30,-28,-57,-84}, 85)) || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-28,-83,-119,125,88,49}, 191))) {
                    continue;
                }
                int sp = line.indexOf(' ');
                int dash = line.indexOf('-');
                if (dash <= 0 || sp <= dash) continue;
                String[] toks = line.trim().split(com.pp.gossiphub.Guard.d(new byte[]{14,2,-69}, 82), 6);
                boolean isBareAnon = (toks.length < 6 || toks[5].trim().length() == 0);
                boolean isLuaHeap = line.contains(com.pp.gossiphub.Guard.d(new byte[]{112,43,7,-25,-55,-4,-88,97,78,29}, 43))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-125,-106,120,90,58,73,-2,-40,-78,-116,81,64,45,7,-26,-58,-85,-70}, 216))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-95,-79,-111,115,6,40,25,-20,-36,-72}, 161))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{114,41,9,-23,-53,-2,-119,103,76,33,51,18,-14,-33}, 41))
                        || line.contains(com.pp.gossiphub.Guard.d(new byte[]{105,57,21,-18,-34,-112}, 50));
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
            raf = new RandomAccessFile(com.pp.gossiphub.Guard.d(new byte[]{59,67,32,30,-13,-128}, 20) + targetPid + com.pp.gossiphub.Guard.d(new byte[]{112,19,-8,-47}, 95), com.pp.gossiphub.Guard.d(new byte[]{103,67}, 21));
            java.nio.channels.FileChannel ch = raf.getChannel();
            byte[] buf = new byte[1048576];
            ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);

            long[] sCodeMap = new long[32]; int nCodeMap = 0;
            long[] sPrice = new long[32]; int nPrice = 0;
            long[] sColl = new long[32]; int nColl = 0;
            long[] sSell = new long[32]; int nSell = 0;
            long gold500Ptr = 0L;

            byte[] bCodeMap = com.pp.gossiphub.Guard.d(new byte[]{112,99,50,14,-4,-43,-108,-103,113,81,16,29,-1,-42,-90,-119,64,77,59}, 29).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bPrice = com.pp.gossiphub.Guard.d(new byte[]{-6,-69,-127,100,67}, 170).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bColl = com.pp.gossiphub.Guard.d(new byte[]{19,0,-30,-63,-87,-120,126,123,45,16,-25,-41,-96,-112}, 80).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bGold500 = com.pp.gossiphub.Guard.d(new byte[]{85,62,28,-21,-125,-8,-36,59}, 50).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell1 = com.pp.gossiphub.Guard.d(new byte[]{78,89,55,22,-16,-42,-80,-90,103,93,48,23}, 29).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] bSell2 = com.pp.gossiphub.Guard.d(new byte[]{31,-50,-61,-86,-126,97,69,37,13,-39,-38,-82,-123,96}, 114).getBytes(java.nio.charset.StandardCharsets.US_ASCII);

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
                                        if (cur != null && cur.startsWith(com.pp.gossiphub.Guard.d(new byte[]{3,-20,-50,-91,-51}, 100))) {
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
