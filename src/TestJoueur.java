public class TestJoueur {

    static int reussis = 0;
    static int echoues = 0;

    static void check(String nom, boolean condition) {
        if (condition) {
            reussis++;
            System.out.println("  [OK]   " + nom);
        } else {
            echoues++;
            System.out.println("  [FAIL] " + nom);
        }
    }

    // Donne n cartes d'une couleur au joueur
    static void donner(Joueur j, Couleur c, int n) {
        for (int i = 0; i < n; i++) {
            j.AjouterCT(new CarteTransport(c));
        }
    }

    // Vide la pioche d'un paquet et compte les cartes obtenues
    static int viderPaquet(Paquet<CarteTransport> p) {
        int n = 0;
        while (p.piocher() != null) {
            n++;
        }
        return n;
    }

    public static void main(String[] args) {
        StationCampus batA = new StationCampus("Belfort Bat A", 0, 0);
        StationCampus fabLab = new StationCampus("FabLab Sevenans", 10, 5);
        StationCampus biblio = new StationCampus("Bibliotheque", 4, 2);

        // ---------------------------------------------------------
        System.out.println("\n=== 1. Paquet ===");
        Paquet<CarteTransport> p = new Paquet<>();
        check("piocher sur paquet vide retourne null", p.piocher() == null);

        p.AjouterCarte(new CarteTransport(Couleur.ROUGE));
        p.AjouterCarte(new CarteTransport(Couleur.BLEU));
        p.AjouterCarte(new CarteTransport(Couleur.VERT));
        p.melanger();
        CarteTransport c1 = p.piocher();
        check("piocher retourne une carte", c1 != null);

        p.defausse(c1);
        check("on peut piocher 3 cartes (2 pioche + 1 remelangee)", viderPaquet(p) == 3);
        check("paquet vraiment vide a la fin", p.piocher() == null);

        // ---------------------------------------------------------
        System.out.println("\n=== 2. Main du joueur ===");
        Joueur j = new Joueur("Alice", 10);
        check("main vide au depart", j.getHand().size() == 0);
        donner(j, Couleur.ROUGE, 3);
        donner(j, Couleur.BLEU, 2);
        donner(j, Couleur.JOKER, 1);
        check("compteCarte ROUGE = 3", j.compteCarte(Couleur.ROUGE) == 3);
        check("compteCarte BLEU = 2", j.compteCarte(Couleur.BLEU) == 2);
        check("compteCarte JOKER = 1", j.compteCarte(Couleur.JOKER) == 1);
        check("compteCarte VERT = 0", j.compteCarte(Couleur.VERT) == 0);

        // ---------------------------------------------------------
        System.out.println("\n=== 3. Achat d'une route coloree ===");
        Paquet<CarteTransport> defausse = new Paquet<>();
        Route r1 = new Route(batA, biblio, 3, Couleur.ROUGE);
        check("peutAcheterRoute vrai (3 rouges, 10 navettes)", j.peutAcheterRoute(r1, 0, 4));
        boolean ok = j.acheterRoute(r1, 0, 4, defausse);
        check("acheterRoute retourne true", ok);
        check("proprietaire = Alice", r1.getProprietaire() == j);
        check("plus de cartes rouges", j.compteCarte(Couleur.ROUGE) == 0);
        check("cartes bleues intactes", j.compteCarte(Couleur.BLEU) == 2);
        check("joker intact", j.compteCarte(Couleur.JOKER) == 1);
        check("navettes: 10 - 3 = 7", j.getNavette() == 7);
        check("route ajoutee a routesPossedes", j.getRoutesPossedes().contains(r1));
        check("3 cartes envoyees a la defausse", viderPaquet(defausse) == 3);

        // ---------------------------------------------------------
        System.out.println("\n=== 4. Achats qui doivent echouer ===");
        // route deja prise
        check("route deja possedee: refuse", !j.acheterRoute(r1, 0, 4, defausse));

        // pas assez de cartes
        Joueur pauvre = new Joueur("Bob", 10);
        donner(pauvre, Couleur.BLEU, 1);
        Route r2 = new Route(biblio, fabLab, 2, Couleur.BLEU);
        int mainAvant = pauvre.getHand().size();
        check("pas assez de cartes: refuse", !pauvre.acheterRoute(r2, 0, 4, defausse));
        check("main inchangee apres echec", pauvre.getHand().size() == mainAvant);
        check("navettes inchangees apres echec", pauvre.getNavette() == 10);
        check("route toujours libre apres echec", r2.getProprietaire() == null);

        // pas assez de navettes
        Joueur sansNavette = new Joueur("Carl", 1);
        donner(sansNavette, Couleur.BLEU, 5);
        check("pas assez de navettes: refuse", !sansNavette.acheterRoute(r2, 0, 4, defausse));

        // jokers invalides
        Joueur dave = new Joueur("Dave", 10);
        donner(dave, Couleur.BLEU, 5);
        check("nbJoker negatif: refuse", !dave.peutAcheterRoute(r2, -1, 4));
        check("trop de jokers demandes: refuse", !dave.peutAcheterRoute(r2, 1, 4));

        // ---------------------------------------------------------
        System.out.println("\n=== 5. Jokers ===");
        Joueur eve = new Joueur("Eve", 10);
        donner(eve, Couleur.VERT, 1);
        donner(eve, Couleur.JOKER, 2);
        Route r3 = new Route(batA, fabLab, 3, Couleur.VERT);
        check("1 vert + 2 jokers pour route de 3: accepte", eve.acheterRoute(r3, 2, 4, defausse));
        check("main vide apres paiement", eve.getHand().size() == 0);
        check("navettes: 10 - 3 = 7", eve.getNavette() == 7);

        // ---------------------------------------------------------
        System.out.println("\n=== 6. Routes grises ===");
        Route grise = new Route(batA, biblio, 2, Couleur.GRIS);
        Joueur gus = new Joueur("Gus", 10);
        donner(gus, Couleur.BLEU, 2);
        donner(gus, Couleur.VERT, 1);
        check("version courte refuse une route grise", !gus.acheterRoute(grise, 0, 4, defausse));
        check("choix GRIS refuse", !gus.peutAcheterRoute(grise, 0, 4, Couleur.GRIS));
        check("choix JOKER refuse", !gus.peutAcheterRoute(grise, 0, 4, Couleur.JOKER));
        check("choix null refuse", !gus.peutAcheterRoute(grise, 0, 4, null));
        check("choix VERT refuse (1 seule carte)", !gus.peutAcheterRoute(grise, 0, 4, Couleur.VERT));
        check("choix BLEU accepte (2 cartes)", gus.acheterRoute(grise, 0, 4, Couleur.BLEU, defausse));
        check("cartes bleues retirees", gus.compteCarte(Couleur.BLEU) == 0);
        check("carte verte gardee", gus.compteCarte(Couleur.VERT) == 1);

        // ---------------------------------------------------------
        System.out.println("\n=== 7. Routes doubles ===");
        Route d1 = new Route(batA, fabLab, 2, Couleur.ROUGE);
        Route d2 = new Route(batA, fabLab, 2, Couleur.BLEU);
        d1.associerVoieParallele(d2);
        Joueur h1 = new Joueur("Hal", 10);
        Joueur h2 = new Joueur("Ida", 10);
        donner(h1, Couleur.ROUGE, 2);
        donner(h2, Couleur.BLEU, 2);
        check("Hal prend la voie rouge", h1.acheterRoute(d1, 0, 2, defausse));
        check("2 joueurs: voie parallele bloquee", !h2.acheterRoute(d2, 0, 2, defausse));
        check("2 joueurs: Ida a toujours ses cartes", h2.compteCarte(Couleur.BLEU) == 2);
        check("4 joueurs: voie parallele libre", h2.acheterRoute(d2, 0, 4, defausse));

        // ---------------------------------------------------------
        System.out.println("\n=== 8. Cartes objectif ===");
        Paquet<CarteObjectif> objectifs = new Paquet<>();
        objectifs.AjouterCarte(new CarteObjectif("Belfort Bat A -> FabLab Sevenans", batA, fabLab, 9));
        objectifs.AjouterCarte(new CarteObjectif("Bat A -> Bibliotheque", batA, biblio, 4));
        objectifs.melanger();

        Joueur obj = new Joueur("Zoe", 10);
        CarteObjectif o1 = objectifs.piocher();
        CarteObjectif o2 = objectifs.piocher();
        obj.AjouterCO(o1);
        obj.AjouterCO(o2);
        check("2 objectifs en main", obj.getObjectives().size() == 2);
        check("paquet d'objectifs vide ensuite", objectifs.piocher() == null);
        check("valeur d'un objectif lisible", o1.getValue() == 9 || o1.getValue() == 4);
        check("objectif pas valide au depart", o1.getDiscription().contains("false"));
        o1.setValider();
        check("setValider fonctionne", o1.getDiscription().contains("true"));

        // ---------------------------------------------------------
        System.out.println("\n=== Resultat ===");
        System.out.println(reussis + " reussis, " + echoues + " echoues");
        if (echoues == 0) {
            System.out.println("Tout passe.");
        }
    }
}