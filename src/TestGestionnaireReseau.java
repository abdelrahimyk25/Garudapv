import java.util.*;

/**
 * Programme de test pour valider les algorithmes du GestionnaireReseau :
 * 1. Test du BFS (Connectivité des stations pour les objectifs).
 * 2. Test du DFS / Backtracking (Calcul du plus long chemin continu sur un carrefour en Y).
 */
public class TestGestionnaireReseau {

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("   TEST DES ALGORITHMES DE GESTIONNAIRE RESEAU   ");
        System.out.println("=================================================\n");

        // 1. Création de stations de test
        StationCampus stBelfort = new StationCampus("Belfort", 100, 100);
        StationCampus stSevenans = new StationCampus("Sevenans", 200, 200);
        StationCampus stMontbeliard = new StationCampus("Montbeliard", 300, 300);
        StationCampus stTgv = new StationCampus("Gare TGV", 250, 150);
        StationCampus stParis = new StationCampus("Paris", 500, 500);

        // 2. Création de routes (en forme de Y à Sevenans)
        // Belfort <-> Sevenans (3 wagons)
        Route r1 = new Route(stBelfort, stSevenans, 3, Couleur.BLEU);
        // Sevenans <-> Montbéliard (4 wagons)
        Route r2 = new Route(stSevenans, stMontbeliard, 4, Couleur.ROUGE);
        // Sevenans <-> Gare TGV (5 wagons)
        Route r3 = new Route(stSevenans, stTgv, 5, Couleur.VERT);

        // 3. Création d'un joueur et attribution des routes
        Joueur alice = new Joueur("Alice", 45);
        alice.getRoutesPossedes().add(r1);
        alice.getRoutesPossedes().add(r2);
        alice.getRoutesPossedes().add(r3);

        // ==========================================================
        // TEST 1 : CONNECTIVITÉ BFS (Objectifs secrets)
        // ==========================================================
        System.out.println("--- 1. TEST BFS DE CONNECTIVITÉ ---");
        boolean conn1 = GestionnaireReseau.sontConnectees(stBelfort, stMontbeliard, alice);
        System.out.println("Belfort -> Montbéliard relié ? : " + conn1 + " (Attendu: true)");

        boolean conn2 = GestionnaireReseau.sontConnectees(stBelfort, stParis, alice);
        System.out.println("Belfort -> Paris relié ?       : " + conn2 + " (Attendu: false)");

        // Test avec une vraie CarteObjectif
        CarteObjectif obj1 = new CarteObjectif("Mission Belfort-TGV", stBelfort, stTgv, 8);
        boolean objValide = GestionnaireReseau.estObjectifValide(obj1, alice);
        System.out.println("Carte Objectif [Belfort -> TGV] validée ? : " + objValide + " (Attendu: true)\n");

        // ==========================================================
        // TEST 2 : PLUS LONG CHEMIN CONTINU (Bonus Grand Voyageur)
        // ==========================================================
        System.out.println("--- 2. TEST PLUS LONG CHEMIN CONTINU (Carrefour en Y) ---");
        System.out.println("Réseau d'Alice : Belfort-Sevenans (3), Sevenans-Montbé (4), Sevenans-TGV (5)");
        System.out.println("Total de tous les wagons d'Alice = 3 + 4 + 5 = 12 wagons.");
        System.out.println("Mais le train ne peut pas bifurquer sans faire demi-tour !");
        System.out.println("Chemins possibles continus :");
        System.out.println(" - Belfort -> Sevenans -> Montbé = 3 + 4 = 7 wagons");
        System.out.println(" - Belfort -> Sevenans -> TGV    = 3 + 5 = 8 wagons");
        System.out.println(" - Montbé  -> Sevenans -> TGV    = 4 + 5 = 9 wagons");

        int plusLong = GestionnaireReseau.plusLongCheminJoueur(alice);
        System.out.println("\n=> Longueur calculée par l'algorithme : " + plusLong + " wagons (Attendu: 9)");

        if (conn1 && !conn2 && objValide && plusLong == 9) {
            System.out.println("\n✅ TOUS LES TESTS SONT PASSÉS AVEC SUCCÈS !");
        } else {
            System.out.println("\n❌ Erreur dans un des tests.");
        }
    }
}
