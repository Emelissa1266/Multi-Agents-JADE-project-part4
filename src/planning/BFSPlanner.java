package planning;

import java.util.*;

/**
 * Planificateur BFS (Breadth-First Search) joint.
 *
 * Explore l'espace des états en largeur pour trouver le plan optimal
 * (minimum d'actions) satisfaisant tous les buts.
 *
 * Gère la contrainte coopérative EmpilerSurTenu :
 *   Y ne doit pas déjà avoir un bloc dessus au moment de l'action.
 */
public class BFSPlanner {

    private final int maxDepth;

    public BFSPlanner(int maxDepth) {
        this.maxDepth = maxDepth;
    }

    /**
     * Vérifie si une action est applicable dans l'état courant.
     */
    public static boolean applicable(Action action, Set<String> faits) {
        // Vérifier toutes les préconditions
        if (!faits.containsAll(action.preconditions)) return false;

        // Contrainte supplémentaire pour EmpilerSurTenu :
        // Y ne doit pas déjà avoir quelque chose dessus
        if (action.estCooperative && action.nom.startsWith("EmpilerSurTenu(")) {
            String[] parts = action.nom
                .substring("EmpilerSurTenu(".length(), action.nom.length() - 1)
                .split(",");
            String Y = parts[3];
            for (String f : faits) {
                if (f.startsWith("sur(") && f.endsWith("," + Y + ")")) return false;
            }
        }
        return true;
    }

    /**
     * Lance la recherche BFS.
     *
     * @param faitsInit état initial
     * @param buts      ensemble de buts à atteindre
     * @param actions   catalogue d'actions disponibles
     * @return plan (liste d'actions) ou null si aucun plan trouvé
     */
    public List<Action> planifier(Set<String> faitsInit, Set<String> buts, List<Action> actions) {
        Set<String> butsSet = new HashSet<>(buts);

        // File BFS : chaque entrée = (état courant, plan jusqu'ici)
        Queue<Noeud> file = new LinkedList<>();
        Set<Set<String>> visites = new HashSet<>();

        file.add(new Noeud(faitsInit, new ArrayList<>()));
        visites.add(faitsInit);

        while (!file.isEmpty()) {
            Noeud noeud = file.poll();

            // Profondeur max atteinte
            if (noeud.plan.size() >= maxDepth) continue;

            // But atteint ?
            if (noeud.faits.containsAll(butsSet)) return noeud.plan;

            // Développer chaque action applicable
            for (Action a : actions) {
                if (applicable(a, noeud.faits)) {
                    Set<String> nouveauxFaits = a.appliquer(noeud.faits);
                    if (!visites.contains(nouveauxFaits)) {
                        visites.add(nouveauxFaits);
                        List<Action> nouveauPlan = new ArrayList<>(noeud.plan);
                        nouveauPlan.add(a);
                        file.add(new Noeud(nouveauxFaits, nouveauPlan));
                    }
                }
            }
        }

        return null; // aucun plan trouvé
    }

    /** Nœud interne du BFS. */
    private static class Noeud {
        final Set<String>  faits;
        final List<Action> plan;

        Noeud(Set<String> faits, List<Action> plan) {
            this.faits = faits;
            this.plan  = plan;
        }
    }
}
