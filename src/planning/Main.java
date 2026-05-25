package planning;

import java.util.*;

import static planning.ConsolePrinter.*;

/**
 * ============================================================
 *  Mini-Projet Partie 4 — Coopération Active Multi-Agents
 *  USTHB — M1 SII — Technologie des Agents — 2025-2026
 * ============================================================
 *
 * Monde des blocs avec 6 blocs (A-F) et 2 robots.
 *
 * Contrainte : Robot2 NE PEUT PAS poser le bloc B.
 * Cela force une coopération via l'action EmpilerSurTenu.
 *
 * But :
 *   - sur(A,B) et surTable(B)  → pile A sur B (coopération obligatoire)
 *   - sur(C,D), sur(D,E), surTable(E) → pile C-D-E (solo)
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("\n" + B + WHT + sep('=', 68) + R);
        System.out.println("  " + B + ORG + "COOPÉRATION ACTIVE — Multi-Agent Blocks World" + R);
        System.out.println("  " + D + "USTHB | M1 SII | Technologie des Agents | 2025-2026" + R);
        System.out.println(B + WHT + sep('=', 68) + R + "\n");

        // ── État initial ──────────────────────────────────────────────
        // Robot1 tient A, Robot2 tient B (et ne peut pas le poser !)
        // C, D, E, F sont libres sur la table
        Set<String> faitsInit = new HashSet<>(Arrays.asList(
            "tient(Robot1,A)",
            "tient(Robot2,B)",
            "surTable(C)", "libre(C)",
            "surTable(D)", "libre(D)",
            "surTable(E)", "libre(E)",
            "surTable(F)", "libre(F)"
        ));

        // ── Buts ─────────────────────────────────────────────────────
        List<String> buts = Arrays.asList(
            "sur(A,B)", "surTable(B)",          // A posé sur B (coopération)
            "sur(C,D)", "sur(D,E)", "surTable(E)" // pile C-D-E (solo)
        );

        afficherMonde("État Initial (coopération forcée) :", faitsInit);

        // ── Construction du catalogue d'actions ──────────────────────
        System.out.println("  " + D + "Construction du catalogue d'actions..." + R);
        List<Action> actions = ActionBuilder.construire();
        long nCoop = actions.stream().filter(a -> a.estCooperative).count();
        System.out.printf("  %sOK%s  %d actions (%s%d coopératives%s)%n%n",
            GRN, R, actions.size(), ORG, nCoop, R);

        // ── Planification BFS ─────────────────────────────────────────
        System.out.println("  " + D + "Recherche BFS joint (maxDepth=20)..." + R);
        long t0 = System.nanoTime();
        BFSPlanner planner = new BFSPlanner(20);
        List<Action> plan  = planner.planifier(faitsInit, new HashSet<>(buts), actions);
        long ms = (System.nanoTime() - t0) / 1_000_000;

        if (plan == null) {
            System.out.println("  " + RED + "Aucun plan trouvé !" + R);
            return;
        }

        long nc = plan.stream().filter(a -> a.estCooperative).count();
        long n1 = plan.stream().filter(a -> a.agent.equals("Robot1")).count();
        long n2 = plan.stream().filter(a -> a.agent.equals("Robot2")).count();

        System.out.printf("  %sPlan trouvé%s — %s%d%s actions en %s%dms%s%n",
            GRN, R, B, plan.size(), R, D, ms, R);
        System.out.printf("    Robot1 solo: %d   Robot2 solo: %d   COOP: %d%n%n",
            n1, n2, nc);

        // ── Affichage ─────────────────────────────────────────────────
        afficherPlan(plan);
        Set<String> faitsFinal = afficherEtapesDetaillees(plan, faitsInit);
        afficherTimeline(plan);
        afficherMonde("État Final :", faitsFinal);
        boolean succes = afficherVerificationButs(buts, faitsFinal);

        sep68();
        if (succes) {
            System.out.println("  " + GRN + B + "SUCCÈS — Coopération active réussie !" + R);
        } else {
            System.out.println("  " + RED + B + "ÉCHEC" + R);
        }
        sep68();

        // ── Export HTML ───────────────────────────────────────────────
        try {
            String outPath = "rapport_coop.html";
            HtmlGenerator.generer(faitsInit, faitsFinal, buts, plan, succes, outPath);
            System.out.printf("%n  %sRapport HTML : %s%s%n%n", GRN, outPath, R);
        } catch (Exception e) {
            System.err.println("Erreur génération HTML : " + e.getMessage());
        }
    }
}
