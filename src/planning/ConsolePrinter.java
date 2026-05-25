package planning;

import java.util.*;

/**
 * Affichage console avec couleurs ANSI — style terminal pro.
 */
public class ConsolePrinter {

    // ── Codes ANSI ──
    static final String R   = "\033[0m";
    static final String B   = "\033[1m";
    static final String D   = "\033[2m";
    static final String RED = "\033[91m";
    static final String GRN = "\033[92m";
    static final String YLW = "\033[93m";
    static final String BLU = "\033[94m";
    static final String MAG = "\033[95m";
    static final String CYN = "\033[96m";
    static final String WHT = "\033[97m";
    static final String ORG = "\033[38;5;208m";

    private static final Map<String, String> BLOC_COLORS = new LinkedHashMap<>();
    static {
        BLOC_COLORS.put("A", RED);
        BLOC_COLORS.put("B", GRN);
        BLOC_COLORS.put("C", BLU);
        BLOC_COLORS.put("D", YLW);
        BLOC_COLORS.put("E", MAG);
        BLOC_COLORS.put("F", CYN);
    }

    static String cb(String b) {
        return BLOC_COLORS.getOrDefault(b, WHT);
    }

    static String sep(char c, int n) {
        return String.valueOf(c).repeat(n);
    }

    // ────────────────────────────────────────────
    //  Affichage du monde des blocs
    // ────────────────────────────────────────────
    public static void afficherMonde(String titre, Set<String> faits) {
        Map<String, List<String>> piles  = WorldState.extrairePiles(faits);
        Map<String, String>       tenus  = WorldState.extraireTenus(faits);
        List<String>              bases  = new ArrayList<>(piles.keySet());
        int hmax = piles.values().stream().mapToInt(List::size).max().orElse(1);

        System.out.println("\n  " + B + CYN + titre + R);
        System.out.println("  " + D + sep('_', 52) + R);

        if (bases.isEmpty()) {
            System.out.println("  (aucun bloc sur la table)");
        } else {
            for (int h = hmax; h >= 1; h--) {
                System.out.print("    ");
                for (String base : bases) {
                    List<String> pile = piles.get(base);
                    if (h <= pile.size()) {
                        String bloc = pile.get(h - 1);
                        System.out.printf("%s[%3s]%s  ", cb(bloc), bloc, R);
                    } else {
                        System.out.print("       ");
                    }
                }
                System.out.println();
            }
            System.out.println("    " + D + "______  ".repeat(bases.size()) + "(table)" + R);
        }

        for (Map.Entry<String, String> e : tenus.entrySet()) {
            String robot = e.getKey();
            String bloc  = e.getValue();
            String col   = robot.contains("1") ? BLU : MAG;
            System.out.printf("    %s[main] %s%s tient %s[%s]%s%n",
                col, robot, R, cb(bloc), bloc, R);
        }
        System.out.println();
    }

    // ────────────────────────────────────────────
    //  Affichage du plan
    // ────────────────────────────────────────────
    public static void afficherPlan(List<Action> plan) {
        System.out.println("\n  " + B + CYN + "PLAN JOINT ENTRELACÉ" + R);
        System.out.println("  " + D + sep('_', 68) + R);

        for (int i = 0; i < plan.size(); i++) {
            Action a = plan.get(i);
            String col, ag, mode;

            if (a.estCooperative) {
                col  = ORG;
                ag   = "Robot1 + Robot2";
                mode = ORG + "COOPÉRATION" + R;
            } else if (a.agent.contains("1")) {
                col  = BLU;
                ag   = a.agent;
                mode = D + "solo" + R;
            } else {
                col  = MAG;
                ag   = a.agent;
                mode = D + "solo" + R;
            }

            System.out.printf("  %3d.  %s%-22s%s  %-44s  %s%n",
                i + 1, col, ag, R, a.nom, mode);
        }
        System.out.println();
    }

    // ────────────────────────────────────────────
    //  Timeline
    // ────────────────────────────────────────────
    public static void afficherTimeline(List<Action> plan) {
        System.out.println("  " + B + CYN + "TIMELINE" + R);

        for (String robot : Arrays.asList("Robot1", "Robot2")) {
            String col = robot.contains("1") ? BLU : MAG;
            System.out.printf("  %s%s%-10s%s", col, B, robot, R);
            for (Action a : plan) {
                if (a.estCooperative)
                    System.out.print(" " + ORG + "[*]" + R);
                else if (a.agent.equals(robot))
                    System.out.print(" " + GRN + "[=]" + R);
                else
                    System.out.print(" " + D + "[.]" + R);
            }
            System.out.println();
        }
        System.out.println();
    }

    // ────────────────────────────────────────────
    //  Trace d'exécution détaillée
    // ────────────────────────────────────────────
    public static Set<String> afficherEtapesDetaillees(List<Action> plan, Set<String> faitsInit) {
        System.out.println("  " + B + CYN + "TRACE D'EXÉCUTION" + R);
        System.out.println("  " + D + sep('_', 60) + R);

        Set<String> faits = new HashSet<>(faitsInit);

        for (int i = 0; i < plan.size(); i++) {
            Action a   = plan.get(i);
            String col = a.estCooperative ? ORG : (a.agent.contains("1") ? BLU : MAG);

            System.out.println("\n  " + B + "Étape " + (i + 1) + R);
            System.out.println("  " + col + "  Action : " + a.nom + R);
            System.out.println("  " + D   + "  Desc.  : " + a.description + R);

            if (BFSPlanner.applicable(a, faits)) {
                faits = new HashSet<>(a.appliquer(faits));
                System.out.println("  " + GRN + "  Status : OK" + R);
            } else {
                System.out.println("  " + RED + "  Status : ÉCHEC" + R);
            }
        }
        System.out.println();
        return faits;
    }

    // ────────────────────────────────────────────
    //  Vérification des buts
    // ────────────────────────────────────────────
    public static boolean afficherVerificationButs(List<String> buts, Set<String> faits) {
        System.out.println("  " + B + CYN + "VÉRIFICATION DES BUTS" + R);
        boolean tousOk = true;
        for (String b : buts) {
            boolean ok = faits.contains(b);
            if (!ok) tousOk = false;
            System.out.printf("  %s%s%s  %s%n",
                ok ? GRN : RED, ok ? "OK  " : "FAIL", R, b);
        }
        System.out.println();
        return tousOk;
    }

    public static void sep68() {
        System.out.println(sep('=', 68));
    }
}
