import java.util.*;

/**
 * Classe utilitaire d'algorithmes de graphe pour le réseau UTBM :
 * 1. Vérification de connectivité par parcours en largeur (BFS) pour les objectifs secrets.
 * 2. Calcul du plus long chemin continu par parcours en profondeur et backtracking (DFS)
 *    pour l'attribution du bonus de 10 points (Grand Voyageur).
 */
public class GestionnaireReseau {

    // =========================================================================
    // 1. VÉRIFICATION DE LA CONNECTIVITÉ (PARCOURS EN LARGEUR - BFS)
    // =========================================================================

    /**
     * Vérifie par parcours en largeur (BFS) si deux stations sont reliées
     * par la liste des routes fournies (les routes possédées par un joueur).
     */
    public static boolean sontConnectees(StationCampus depart, StationCampus arrivee, List<Route> routesDuJoueur) {
        // Cas évident : si départ et arrivée sont identiques
        if (depart.getNom().equals(arrivee.getNom())) {
            return true;
        }

        if (routesDuJoueur == null || routesDuJoueur.isEmpty()) {
            return false;
        }

        // Ensemble des stations déjà visitées (par leur nom pour éviter les boucles)
        Set<String> visites = new HashSet<>();

        // File d'attente pour le BFS (contient les stations à explorer)
        Queue<StationCampus> file = new LinkedList<>();

        // Initialisation avec la station de départ
        file.add(depart);
        visites.add(depart.getNom());

        // Boucle principale : tant qu'il y a des stations à explorer
        while (!file.isEmpty()) {
            StationCampus stationCourante = file.poll();

            // Si on a atteint la station d'arrivée : Objectif validé !
            if (stationCourante.getNom().equals(arrivee.getNom())) {
                return true;
            }

            // On explore toutes les routes du joueur
            for (Route r : routesDuJoueur) {
                StationCampus voisine = null;

                // Une route relie deux stations A <-> B (bidirectionnelle)
                if (r.getStationA().getNom().equals(stationCourante.getNom())) {
                    voisine = r.getStationB();
                } else if (r.getStationB().getNom().equals(stationCourante.getNom())) {
                    voisine = r.getStationA();
                }

                // Si on a trouvé une station voisine et qu'elle n'a pas encore été visitée
                if (voisine != null && !visites.contains(voisine.getNom())) {
                    visites.add(voisine.getNom());
                    file.add(voisine);
                }
            }
        }

        // Si la file se vide sans avoir atteint l'arrivée : pas de chemin continu
        return false;
    }

    /**
     * Surcharge pratique qui prend directement un objet Joueur en paramètre.
     */
    public static boolean sontConnectees(StationCampus depart, StationCampus arrivee, Joueur joueur) {
        if (joueur == null || joueur.getRoutesPossedes() == null) {
            return false;
        }
        return sontConnectees(depart, arrivee, joueur.getRoutesPossedes());
    }

    /**
     * Vérifie si un objectif secret précis d'un joueur est complété.
     */
    public static boolean estObjectifValide(CarteObjectif objectif, Joueur joueur) {
        if (objectif == null || joueur == null) {
            return false;
        }
        return sontConnectees(objectif.getDeparture(), objectif.getDestination(), joueur);
    }


    // =========================================================================
    // 2. PLUS LONG CHEMIN CONTINU (DFS / BACKTRACKING - BONUS GRAND VOYAGEUR)
    // =========================================================================

    /**
     * Méthode récursive de backtracking : explore toutes les chaînes continues de routes
     * à partir d'une station donnée sans jamais emprunter deux fois la même route.
     */
    public static int plusLongCheminDepuis(StationCampus courante, List<Route> routesDuJoueur, Set<Route> routesUtilisees) {
        int maxSousChemin = 0;

        // 1. On regarde toutes les routes du joueur
        for (Route r : routesDuJoueur) {

            // 2. Si cette route n'a PAS encore été utilisée par notre train
            if (!routesUtilisees.contains(r)) {

                // 3. Est-ce que la route touche notre station courante ?
                StationCampus suivante = null;
                if (r.getStationA().getNom().equals(courante.getNom())) {
                    suivante = r.getStationB();
                } else if (r.getStationB().getNom().equals(courante.getNom())) {
                    suivante = r.getStationA();
                }

                // 4. Si la route est bien branchée à notre station : ON AVANCE !
                if (suivante != null) {
                    // A) On pose notre caillou sur le rail (on marque la route)
                    routesUtilisees.add(r);

                    // B) ON AVANCE : Appel récursif sur la station suivante
                    int longueur = r.getLongueur() + plusLongCheminDepuis(suivante, routesDuJoueur, routesUtilisees);

                    // C) On met à jour notre record si ce chemin est plus long
                    if (longueur > maxSousChemin) {
                        maxSousChemin = longueur;
                    }

                    // D) LE DEMI-TOUR (Backtrack) : On libère le rail pour d'autres embranchements
                    routesUtilisees.remove(r);
                }
            }
        }

        // 5. On renvoie la plus grande longueur trouvée depuis cette station
        return maxSousChemin;
    }

    /**
     * Calcule la longueur maximale de la chaîne continue de wagons d'un joueur.
     * Teste chaque station du joueur comme point de départ possible.
     */
    public static int plusLongCheminJoueur(List<Route> routesDuJoueur) {
        if (routesDuJoueur == null || routesDuJoueur.isEmpty()) {
            return 0;
        }

        // Récupérer toutes les stations uniques touchées par les routes du joueur
        Set<String> nomsStationsVues = new HashSet<>();
        List<StationCampus> stationsDuJoueur = new ArrayList<>();

        for (Route r : routesDuJoueur) {
            if (nomsStationsVues.add(r.getStationA().getNom())) {
                stationsDuJoueur.add(r.getStationA());
            }
            if (nomsStationsVues.add(r.getStationB().getNom())) {
                stationsDuJoueur.add(r.getStationB());
            }
        }

        int recordMax = 0;

        // On teste chaque station comme point de départ potentiel
        for (StationCampus depart : stationsDuJoueur) {
            Set<Route> routesUtilisees = new HashSet<>();
            int distance = plusLongCheminDepuis(depart, routesDuJoueur, routesUtilisees);
            if (distance > recordMax) {
                recordMax = distance;
            }
        }

        return recordMax;
    }

    /**
     * Surcharge pratique prenant directement le joueur en paramètre.
     */
    public static int plusLongCheminJoueur(Joueur joueur) {
        if (joueur == null || joueur.getRoutesPossedes() == null) {
            return 0;
        }
        return plusLongCheminJoueur(joueur.getRoutesPossedes());
    }
}
