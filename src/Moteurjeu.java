import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Moteurjeu {
    private Plateau plateau;
    private List<Joueur> joueurs;
    private Paquet<CarteTransport> piocheTransport;
    private Paquet<CarteObjectif> piocheObjectif;
    private ArrayList<CarteTransport> cartesVisibles;
    private Scanner scanner;


    // Constructeur : prépare le plateau et les deux pioches mélangées
    public Moteurjeu() {
        this.plateau = new Plateau();
        this.joueurs = new ArrayList<>();
        this.scanner = new Scanner(System.in);
        this.piocheTransport = new Paquet<>();
        this.piocheObjectif = new Paquet<>();
        this.cartesVisibles = new ArrayList<>();

        // Remplissage du paquet de cartes transport (10 cartes par couleur sauf GRIS)
        for (Couleur c : Couleur.values()) {
            if (c != Couleur.GRIS) {
                for (int i = 0; i < 10; i++) {
                    piocheTransport.AjouterCarte(new CarteTransport(c));
                }
            }
        }
        piocheTransport.melanger();

        // Remplissage des objectifs avec les stations du plateau
        List<StationCampus> st = plateau.geStationCampus();
        piocheObjectif.AjouterCarte(new CarteObjectif("Belfort - Montbeliard", st.get(0), st.get(2), 8));
        piocheObjectif.AjouterCarte(new CarteObjectif("Sevenans - GareTGV", st.get(1), st.get(3), 5));
        piocheObjectif.melanger();
    }

    // Crée les joueurs (1 humain + 1 IA) et distribue 4 cartes transport + 1 objectif
    public void initialisationJoueur() {
        System.out.println("=== LES AVENTURIERS DU RAIL - UTBM ===");
        System.out.print("Nom du joueur humain : ");
        String nom = scanner.nextLine();

        Joueur j1 = new Joueur(nom, 20);
        joueurs.add(j1);
        joueurs.add(new JoueurIA("Bot UTBM", 20));

        for (Joueur j : joueurs) {
            for (int i = 0; i < 4; i++) {
                CarteTransport ct = piocheTransport.piocher();
                if (ct != null) {
                    j.AjouterCT(ct);
                }
            }
            CarteObjectif co = piocheObjectif.piocher();
            if (co != null) {
                j.AjouterCO(co);
            }
        }
        initialiserCartesVisibles();
    }

    // Boucle principale de jeu + décompte final
    public void lancerPartie() {
        boolean partieFinie = false;

        while (!partieFinie) {
            for (Joueur j : joueurs) {
                System.out.println("\n----------------------------------------");
                System.out.println("Tour de : " + j.getName() + " (Navettes : " + j.getNavette() + ")");

                if (j instanceof JoueurIA) {
                    int nbRoutesAvant = j.getRoutesPossedes().size();
                    ((JoueurIA) j).JouerTourIA(plateau.getRoutes(), piocheTransport);
                    if (j.getRoutesPossedes().size() > nbRoutesAvant) {
                        System.out.println(j.getName() + " a achete une route !");
                    } else {
                        System.out.println(j.getName() + " a pioche une carte transport.");
                    }
                } else {
                    if (!jouerTourHumain(j)) {
                        partieFinie = true;
                        break;
                    }
                }

                // Condition de fin : un joueur n'a plus que 2 navettes ou moins, ou plus aucune route libre
                if (j.getNavette() <= 2 || toutesRoutesPrises()) {
                    partieFinie = true;
                    break;
                }
            }
        }

        afficherResultatsFinaux();
    }

    private boolean jouerTourHumain(Joueur j) {
        afficherMainEtObjectifs(j);
        System.out.println("Que voulez-vous faire ?");
        System.out.println("  1 - Piocher 2 cartes transport");
        System.out.println("  2 - Acheter une route");
        System.out.println("  3 - Terminer la partie et calculer les scores");
        System.out.print("Votre choix : ");
        int choix = lireEntier();

        if (choix == 3) {
            return false;
        } else if (choix == 1) {
           piocheTransport(j);
        } else if (choix == 2) {
            List<Route> routes = plateau.getRoutes();
            System.out.println("\nRoutes du plateau :");
            for (int i = 0; i < routes.size(); i++) {
                Route r = routes.get(i);
                String etat = (r.getProprietaire() == null) ? "LIBRE" : "Prise par " + r.getProprietaire().getName();
                System.out.println("  [" + i + "] " + r.getStationA().getNom() + " <-> " + r.getStationB().getNom()
                        + " | Couleur : " + r.getCouleur() + " | Longueur : " + r.getLongueur() + " | " + etat);
            }
            System.out.print("Numero de la route a acheter : ");
            int index = lireEntier();

            if (index < 0 || index >= routes.size()) {
                System.out.println("Numero invalide, tour annule.");
                return true;
            }

            Route routeChoisie = routes.get(index);
            Couleur couleurPaiement = routeChoisie.getCouleur();
            if (couleurPaiement == Couleur.GRIS) {
                System.out.print("Route grise ! Quelle couleur utiliser (ex: ROUGE, BLEU, VERT...) : ");
                try {
                    couleurPaiement = Couleur.valueOf(scanner.next().trim().toUpperCase());
                } catch (IllegalArgumentException e) {
                    System.out.println("Couleur inconnue.");
                    return true;
                }
            }

            System.out.print("Combien de JOKER utiliser (0 si aucun) : ");
            int nbJoker = lireEntier();

            boolean achetee = j.acheterRoute(routeChoisie, nbJoker, joueurs.size(), couleurPaiement, piocheTransport);
            if (achetee) {
                System.out.println("Route achetee avec succes !");
            } else {
                System.out.println("Achat impossible (cartes insuffisantes ou route indisponible).");
            }
        } else {
            System.out.println("Choix inconnu, vous passez votre tour.");
        }
        return true;
    }

    private void afficherMainEtObjectifs(Joueur j) {
     System.out.println("\n == Votre main ===");
     
     for (Couleur c : Couleur.values()){
        int nombre = j.compteCarte(c);
        if (nombre > 0) {
            System.out.println(c + ":" + nombre);
        }
     }
     System.out.println("\n Total de cartes : " + j.getHand().size());
     System.out.println("\n == Vos objectifs ==");

     for (CarteObjectif o : j.getObjectives()){
        System.out.println(o.getTitle() + "(" + o.getValue() + " pts)");
     }
    }

    private boolean toutesRoutesPrises() {
        for (Route r : plateau.getRoutes()) {
            if (r.estDisponible(joueurs.size())) {
                return false;
            }
        }
        return true;
    }

    private int lireEntier() {
        while (!scanner.hasNextInt()) {
            scanner.next();
            System.out.print("Veuillez entrer un nombre : ");
        }
        return scanner.nextInt();
    }

    // Calcul des scores finaux avec GestionnaireReseau (BFS + DFS)
    private void afficherResultatsFinaux() {
        System.out.println("\n========================================");
        System.out.println("           FIN DE LA PARTIE             ");
        System.out.println("========================================");

        // 1. Trouver la longueur maximale du plus long chemin continu (DFS)
        int recordChemin = 0;
        for (Joueur j : joueurs) {
            int chemin = GestionnaireReseau.plusLongCheminJoueur(j);
            if (chemin > recordChemin) {
                recordChemin = chemin;
            }
        }

        Joueur gagnant = null;
        int meilleurScore = Integer.MIN_VALUE;

        // 2. Calculer et afficher le score de chaque joueur
        for (Joueur j : joueurs) {
            int scoreTotal = 0;

            // Points des routes posées
            for (Route r : j.getRoutesPossedes()) {
                scoreTotal += pointsRoute(r.getLongueur());
            }

            // Validation des cartes objectifs (BFS)
            for (CarteObjectif o : j.getObjectives()) {
                if (GestionnaireReseau.estObjectifValide(o, j)) {
                    o.setValider();
                    scoreTotal += o.getValue();
                    System.out.println(j.getName() + " a reussi l'objectif '" + o.getTitle() + "' (+" + o.getValue() + " pts)");
                } else {
                    scoreTotal -= o.getValue();
                    System.out.println(j.getName() + " a echoue l'objectif '" + o.getTitle() + "' (-" + o.getValue() + " pts)");
                }
            }

            // Bonus Grand Voyageur (+10 pts)
            int longChemin = GestionnaireReseau.plusLongCheminJoueur(j);
            if (longChemin > 0 && longChemin == recordChemin) {
                scoreTotal += 10;
                System.out.println(j.getName() + " remporte le bonus Grand Voyageur (+10 pts, chemin de " + longChemin + " wagons)");
            }

            System.out.println("=> Score final de " + j.getName() + " : " + scoreTotal + " points\n");

            if (scoreTotal > meilleurScore) {
                meilleurScore = scoreTotal;
                gagnant = j;
            }
        }

        if (gagnant != null) {
            System.out.println("VAINQUEUR : " + gagnant.getName() + " avec " + meilleurScore + " points !");
        }
    }

    private int pointsRoute(int longueur) {
        switch (longueur) {
            case 1: return 1;
            case 2: return 2;
            case 3: return 4;
            case 4: return 7;
            case 5: return 10;
            case 6: return 15;
            default: return longueur * 2;
        }
    }

    private void initialiserCartesVisibles(){
        for (int i = 0; i < 5; i++){
            CarteTransport carte = piocheTransport.piocher();
            if (carte != null){
                cartesVisibles.add(carte);
            }
    }
    }

    private void afficherCartesVisibles(){
        System.out.println("== Cartes Visibles == ");
        for (int i = 0; i < cartesVisibles.size(); i++){
            System.out.println((i+1) + "-" + cartesVisibles.get(i).getCouleur());
                }
    }

    public void piocheTransport(Joueur j){
        int nbCartes = 0;
        while (nbCartes < 2) {
            afficherCartesVisibles();

            System.out.println("Carte" + (nbCartes+1) +"/2");
            System.out.println("D'ou voulez-vous piocher ?");
            System.out.println("[1] - Paquet");
            System.out.println("[2] - Cartes Visibles");
            
            int choix = lireEntier();
           
            if (choix == 1){
                CarteTransport carte = piocheTransport.piocher();
                if (carte == null){
                System.out.println("La pioche est vide !");

                boolean VisibleDisponible = false;

                for (CarteTransport c : cartesVisibles){
                    if (nbCartes == 0 || c.getCouleur() != Couleur.JOKER){
                        VisibleDisponible = true;
                        break;
                    }
                }
                if (!VisibleDisponible){
                    break;
                } 
                    continue;
                }
            
            
            j.AjouterCT(carte);
            nbCartes++;

            System.out.println("Vous avez pioche : " + carte.getCouleur());
           } else if (choix == 2){
            System.out.print("Numero de la carte visible : ");
            int index = lireEntier() - 1;

            if (index < 0 || index >= cartesVisibles.size()){
                System.out.println("Numero invalide !");
                continue;
            }
            CarteTransport card = cartesVisibles.get(index);
            if (nbCartes == 1 && card.getCouleur() == Couleur.JOKER){
                System.out.println("Vous ne pouver pas prendre ce joker");
                continue;
            }
            j.AjouterCT(card);
            CarteTransport nouvelle = piocheTransport.piocher();
            if (nouvelle != null){
                cartesVisibles.set(index, nouvelle);
        }else{
            cartesVisibles.remove(index);
        }
        System.out.println("Vous avez pioche : " + card.getCouleur());
        nbCartes++;
        if (card.getCouleur() == Couleur.JOKER){
            break;
        }
    } else {
        System.out.println("Choix invalide !");
    }
}
}
    public static void main(String[] args) {
        Moteurjeu jeu = new Moteurjeu();
        jeu.initialisationJoueur();
        jeu.lancerPartie();
    }
}
