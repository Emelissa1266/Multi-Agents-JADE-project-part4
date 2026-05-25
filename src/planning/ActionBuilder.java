package planning;

import java.util.*;

/**
 * Construit le catalogue complet des actions STRIPS pour le monde des blocs.
 *
 * Actions solo :
 *   - Prendre(R, X)      : R saisit X sur la table
 *   - Poser(R, X)        : R repose X sur la table
 *   - Depiler(R, X, Y)   : R saisit X qui était sur Y
 *   - Empiler(R, X, Y)   : R pose X sur Y
 *
 * Action coopérative :
 *   - EmpilerSurTenu(R_poseur, X, R_teneur, Y) :
 *     R_poseur pose X sur Y que R_teneur tient en l'air
 */
public class ActionBuilder {

    private static final List<String> BLOCS  = Arrays.asList("A","B","C","D","E","F");
    private static final List<String> ROBOTS = Arrays.asList("Robot1","Robot2");

    // Robot2 ne peut pas poser B (contrainte du problème)
    private static final String ROBOT_INTERDIT = "Robot2";
    private static final String BLOC_INTERDIT  = "B";

    public static List<Action> construire() {
        List<Action> actions = new ArrayList<>();

        for (String R : ROBOTS) {
            for (String X : BLOCS) {

                // ── Prendre(R, X) ──
                actions.add(new Action(
                    "Prendre(" + R + "," + X + ")", R,
                    Arrays.asList("surTable(" + X + ")", "libre(" + X + ")", "mainVide(" + R + ")"),
                    Arrays.asList("tient(" + R + "," + X + ")"),
                    Arrays.asList("surTable(" + X + ")", "libre(" + X + ")", "mainVide(" + R + ")"),
                    false,
                    R + " saisit " + X + " sur la table"
                ));

                // ── Poser(R, X) — sauf si interdit ──
                if (!(R.equals(ROBOT_INTERDIT) && X.equals(BLOC_INTERDIT))) {
                    actions.add(new Action(
                        "Poser(" + R + "," + X + ")", R,
                        Arrays.asList("tient(" + R + "," + X + ")"),
                        Arrays.asList("surTable(" + X + ")", "libre(" + X + ")", "mainVide(" + R + ")"),
                        Arrays.asList("tient(" + R + "," + X + ")"),
                        false,
                        R + " repose " + X + " sur la table"
                    ));
                }

                for (String Y : BLOCS) {
                    if (X.equals(Y)) continue;

                    // ── Depiler(R, X, Y) ──
                    actions.add(new Action(
                        "Depiler(" + R + "," + X + "," + Y + ")", R,
                        Arrays.asList("sur(" + X + "," + Y + ")", "libre(" + X + ")", "mainVide(" + R + ")"),
                        Arrays.asList("tient(" + R + "," + X + ")", "libre(" + Y + ")"),
                        Arrays.asList("sur(" + X + "," + Y + ")", "libre(" + X + ")", "mainVide(" + R + ")"),
                        false,
                        R + " saisit " + X + " qui était sur " + Y
                    ));

                    // ── Empiler(R, X, Y) ──
                    actions.add(new Action(
                        "Empiler(" + R + "," + X + "," + Y + ")", R,
                        Arrays.asList("tient(" + R + "," + X + ")", "libre(" + Y + ")"),
                        Arrays.asList("sur(" + X + "," + Y + ")", "libre(" + X + ")", "mainVide(" + R + ")"),
                        Arrays.asList("tient(" + R + "," + X + ")", "libre(" + Y + ")"),
                        false,
                        R + " pose " + X + " sur " + Y
                    ));
                }
            }
        }

        // ── EmpilerSurTenu(R_poseur, X, R_teneur, Y) — coopératives ──
        for (String Rp : ROBOTS) {
            for (String Rt : ROBOTS) {
                if (Rp.equals(Rt)) continue;
                for (String X : BLOCS) {
                    for (String Y : BLOCS) {
                        if (X.equals(Y)) continue;
                        actions.add(new Action(
                            "EmpilerSurTenu(" + Rp + "," + X + "," + Rt + "," + Y + ")",
                            "COOP",
                            Arrays.asList("tient(" + Rp + "," + X + ")", "tient(" + Rt + "," + Y + ")"),
                            Arrays.asList(
                                "sur(" + X + "," + Y + ")",
                                "surTable(" + Y + ")",
                                "libre(" + X + ")",
                                "mainVide(" + Rp + ")",
                                "mainVide(" + Rt + ")"
                            ),
                            Arrays.asList("tient(" + Rp + "," + X + ")", "tient(" + Rt + "," + Y + ")"),
                            true,
                            Rp + " pose " + X + " sur " + Y
                                + " que " + Rt + " tient en l'air — synchronisation physique"
                        ));
                    }
                }
            }
        }

        return actions;
    }
}
