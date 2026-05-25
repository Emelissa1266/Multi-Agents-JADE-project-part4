package planning;

import java.util.*;

/**
 * Représente une action STRIPS.
 * Chaque action a des préconditions, des ajouts et des suppressions.
 */
public class Action {

    public final String       nom;
    public final String       agent;          // "Robot1", "Robot2", ou "COOP"
    public final List<String> preconditions;
    public final List<String> ajouts;
    public final List<String> suppressions;
    public final boolean      estCooperative;
    public final String       description;

    public Action(String nom, String agent,
                  List<String> preconditions,
                  List<String> ajouts,
                  List<String> suppressions,
                  boolean estCooperative,
                  String description) {
        this.nom            = nom;
        this.agent          = agent;
        this.preconditions  = Collections.unmodifiableList(preconditions);
        this.ajouts         = Collections.unmodifiableList(ajouts);
        this.suppressions   = Collections.unmodifiableList(suppressions);
        this.estCooperative = estCooperative;
        this.description    = description;
    }

    /**
     * Applique l'action sur un ensemble de faits.
     * Retourne le nouvel ensemble (immuable).
     */
    public Set<String> appliquer(Set<String> faits) {
        Set<String> result = new HashSet<>(faits);
        result.removeAll(suppressions);
        result.addAll(ajouts);
        return Collections.unmodifiableSet(result);
    }

    @Override
    public String toString() {
        return nom;
    }
}
