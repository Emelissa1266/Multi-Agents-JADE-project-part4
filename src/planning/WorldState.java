package planning;

import java.util.*;

/**
 * Utilitaires pour analyser et afficher l'état du monde des blocs.
 */
public class WorldState {

    private static final List<String> BLOCS = Arrays.asList("A","B","C","D","E","F");

    /**
     * Extrait les piles de blocs depuis un ensemble de faits STRIPS.
     * Retourne une map : base → pile (du bas vers le haut).
     */
    public static Map<String, List<String>> extrairePiles(Set<String> faits) {
        Set<String>         surTable = new HashSet<>();
        Map<String, String> sur      = new HashMap<>(); // X → Y signifie X est sur Y

        for (String f : faits) {
            if (f.startsWith("surTable(")) {
                surTable.add(f.substring(9, f.length() - 1));
            } else if (f.startsWith("sur(")) {
                String inner = f.substring(4, f.length() - 1);
                String[] xy  = inner.split(",");
                sur.put(xy[0], xy[1]); // xy[0] est sur xy[1]
            }
        }

        Map<String, List<String>> piles = new LinkedHashMap<>();
        List<String> bases = new ArrayList<>(surTable);
        Collections.sort(bases);

        for (String base : bases) {
            List<String> pile = new ArrayList<>();
            pile.add(base);
            String cur = base;
            while (true) {
                String top = null;
                for (Map.Entry<String, String> e : sur.entrySet()) {
                    if (e.getValue().equals(cur)) { top = e.getKey(); break; }
                }
                if (top == null) break;
                pile.add(top);
                cur = top;
            }
            piles.put(base, pile);
        }
        return piles;
    }

    /**
     * Retourne les blocs tenus par les robots.
     * Map : robot → bloc
     */
    public static Map<String, String> extraireTenus(Set<String> faits) {
        Map<String, String> tenus = new LinkedHashMap<>();
        for (String f : faits) {
            if (f.startsWith("tient(")) {
                String inner = f.substring(6, f.length() - 1);
                String[] rx  = inner.split(",");
                tenus.put(rx[0], rx[1]);
            }
        }
        return tenus;
    }

    /**
     * Applique un plan sur un état initial et retourne l'état final.
     */
    public static Set<String> appliquerPlan(Set<String> faitsInit, List<Action> plan) {
        Set<String> faits = new HashSet<>(faitsInit);
        for (Action a : plan) {
            faits = new HashSet<>(a.appliquer(faits));
        }
        return faits;
    }
}
