import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Contrôleur/Modèle complet d'une partie des Aventuriers du Rail — UTBM.
 * Gère les règles officielles : pioche (avec règle du joker et réinitialisation
 * à 3 jokers visibles), prise de routes (colorées, grises, doubles), objectifs
 * (choix initial 2/4 puis 1/3), dernier tour, calcul des scores (BFS + DFS via
 * GestionnaireReseau) et départage des égalités.
 */
public class Partie {

    public static final int NAVETTES_INITIALES = 20;
    public static final int NB_CARTES_VISIBLES = 5;
    public static final int BONUS_CHEMIN_LONG = 10;

    /** Interface Observateur pour notifier la vue Swing à chaque changement. */
    public interface GameListener {
        void onPartieMiseAJour();
        void onMessage(String message);
    }

    /** Configuration simple d'un joueur au lancement d'une partie. */
    public static class ConfigJoueur {
        public final String nom;
        public final boolean estIA;

        public ConfigJoueur(String nom, boolean estIA) {
            this.nom = nom;
            this.estIA = estIA;
        }
    }

    /** Bilan final détaillé d'un joueur. */
    public static class ResultatJoueur {
        public final Joueur joueur;
        public final int pointsRoutes;
        public final int pointsObjectifs;
        public final int nbObjectifsReussis;
        public final int nbObjectifsEchoues;
        public final int longueurPlusLongChemin;
        public final boolean aBonusChemin;
        public final int scoreTotal;

        public ResultatJoueur(Joueur joueur, int pointsRoutes, int pointsObjectifs,
                              int nbObjectifsReussis, int nbObjectifsEchoues,
                              int longueurPlusLongChemin, boolean aBonusChemin, int scoreTotal) {
            this.joueur = joueur;
            this.pointsRoutes = pointsRoutes;
            this.pointsObjectifs = pointsObjectifs;
            this.nbObjectifsReussis = nbObjectifsReussis;
            this.nbObjectifsEchoues = nbObjectifsEchoues;
            this.longueurPlusLongChemin = longueurPlusLongChemin;
            this.aBonusChemin = aBonusChemin;
            this.scoreTotal = scoreTotal;
        }
    }

    // --- 1. ÉLÉMENTS DU MODÈLE ---
    private Plateau plateau;
    private ArrayList<Joueur> joueurs;
    private ArrayList<StationCampus> stations;
    private ArrayList<Route> routes;
    private Paquet<CarteTransport> paquetTransport;
    private Paquet<CarteObjectif> paquetObjectifs;
    private ArrayList<CarteTransport> cartesVisibles;

    // --- 2. GESTION DU TOUR EN COURS ---
    private int indexJoueurActif;
    private EtatTour etatTour;
    private ArrayList<CarteObjectif> objectifsProposes;
    private int minObjectifsAGarder;
    private boolean phaseInitialeObjectifs;
    private int indexChoixInitial;

    // --- 3. GESTION DE LA FIN DE PARTIE ---
    private boolean dernierTourDeclenche;
    private int toursRestantsDernierTour;
    private boolean estTerminee;
    private List<ResultatJoueur> classementFinal;
    private List<Joueur> vainqueurs;

    // --- 4. ARCHITECTURE MVC ---
    private List<GameListener> listeners;
    private String dernierMessage;
    private List<String> historiqueActions;
    private Route derniereRoutePrise;
    private String dernierResumeIA;
    private int indexDerniereIA = -1;
    private boolean modeResumeIA = false;

    /** Constructeur par défaut : 1 humain + 1 Bot UTBM. */
    public Partie() {
        this(List.of(
                new ConfigJoueur("Joueur 1", false),
                new ConfigJoueur("Bot UTBM", true)
        ));
    }

    /** Constructeur principal prenant la configuration des 2 à 4 joueurs. */
    public Partie(List<ConfigJoueur> configs) {
        if (configs == null || configs.size() < 2 || configs.size() > 5) {
            throw new IllegalArgumentException("Une partie nécessite entre 2 et 5 joueurs.");
        }

        this.listeners = new ArrayList<>();
        this.joueurs = new ArrayList<>();
        this.cartesVisibles = new ArrayList<>();
        this.objectifsProposes = new ArrayList<>();
        this.classementFinal = new ArrayList<>();
        this.vainqueurs = new ArrayList<>();
        this.dernierMessage = "";
        this.historiqueActions = new ArrayList<>();
        this.derniereRoutePrise = null;
        this.dernierResumeIA = "";

        // 1. Plateau UTBM
        this.plateau = new Plateau();
        this.stations = new ArrayList<>(plateau.geStationCampus());
        this.routes = new ArrayList<>(plateau.getRoutes());

        // 2. Paquet de cartes transport officiel (12 x 8 couleurs + 14 Jokers = 110)
        this.paquetTransport = new Paquet<>();
        for (Couleur c : Couleur.values()) {
            if (c != Couleur.GRIS && c != Couleur.JOKER) {
                for (int i = 0; i < 12; i++) {
                    paquetTransport.AjouterCarte(new CarteTransport(c));
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            paquetTransport.AjouterCarte(new CarteTransport(Couleur.JOKER));
        }
        paquetTransport.melanger();

        // 3. Paquet d'objectifs
        this.paquetObjectifs = plateau.creerPaquetObjectifs();

        // 4. Création des joueurs + distribution initiale de 4 cartes transport
        for (ConfigJoueur cfg : configs) {
            String nom = (cfg.nom == null || cfg.nom.isBlank()) ? "Joueur" : cfg.nom.trim();
            Joueur j = cfg.estIA ? new JoueurIA(nom, NAVETTES_INITIALES) : new Joueur(nom, NAVETTES_INITIALES);
            for (int i = 0; i < 4; i++) {
                CarteTransport ct = paquetTransport.piocher();
                if (ct != null) {
                    j.AjouterCT(ct);
                }
            }
            joueurs.add(j);
        }

        // 5. Initialisation du marché de 5 cartes visibles
        initialiserCartesVisibles();

        // 6. Distribution initiale des objectifs (4 chacun, au moins 2 à conserver)
        this.indexJoueurActif = 0;
        this.dernierTourDeclenche = false;
        this.toursRestantsDernierTour = 0;
        this.estTerminee = false;
        this.phaseInitialeObjectifs = true;
        this.indexChoixInitial = 0;
        preparerProchainChoixInitial();
    }

    // =========================================================================
    // OBSERVATEURS
    // =========================================================================

    public void addListener(GameListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    private void notifierMiseAJour() {
        for (GameListener l : new ArrayList<>(listeners)) {
            l.onPartieMiseAJour();
        }
    }

    private void publierMessage(String msg) {
        if (modeResumeIA) {
            return;
        }
        this.dernierMessage = msg;
        this.historiqueActions.add(msg);
        if (this.historiqueActions.size() > 30) {
            this.historiqueActions.remove(0);
        }
        for (GameListener l : new ArrayList<>(listeners)) {
            l.onMessage(msg);
        }
    }

    private void publierActionIA(Joueur ia, String msg) {
        this.indexDerniereIA = joueurs.indexOf(ia);
        this.dernierResumeIA = msg;
        this.dernierMessage = msg;
        this.historiqueActions.add(msg);
        if (this.historiqueActions.size() > 30) {
            this.historiqueActions.remove(0);
        }
        for (GameListener l : new ArrayList<>(listeners)) {
            l.onMessage(msg);
        }
    }

    // =========================================================================
    // INITIALISATION DES CARTES VISIBLES ET OBJECTIFS
    // =========================================================================

    private void initialiserCartesVisibles() {
        cartesVisibles.clear();
        for (int i = 0; i < NB_CARTES_VISIBLES; i++) {
            CarteTransport c = paquetTransport.piocher();
            if (c != null) {
                cartesVisibles.add(c);
            }
        }
        verifierReinitialisationJokers();
    }

    /**
     * Règle officielle : si au moins 3 des 5 cartes visibles sont des Jokers,
     * défausser immédiatement les 5 cartes et en retourner 5 nouvelles.
     */
    private void verifierReinitialisationJokers() {
        int tentatives = 0;
        while (compterJokersVisibles() >= 3 && tentatives < 10) {
            tentatives++;
            // Vérifie qu'on ne boucle pas indéfiniment si presque que des jokers restent
            int nbDispoNonJoker = compterNonJokersEnJeu();
            for (CarteTransport c : cartesVisibles) {
                paquetTransport.defausse(c);
            }
            cartesVisibles.clear();
            for (int i = 0; i < NB_CARTES_VISIBLES; i++) {
                CarteTransport c = paquetTransport.piocher();
                if (c != null) {
                    cartesVisibles.add(c);
                }
            }
            if (tentatives == 1) {
                publierMessage("3 Jokers visibles ! Le marché a été renouvelé.");
            }
            if (nbDispoNonJoker < 3) {
                break;
            }
        }
    }

    private int compterJokersVisibles() {
        int nb = 0;
        for (CarteTransport c : cartesVisibles) {
            if (c.getCouleur() == Couleur.JOKER) {
                nb++;
            }
        }
        return nb;
    }

    private int compterNonJokersEnJeu() {
        int nb = 0;
        for (CarteTransport c : cartesVisibles) {
            if (c.getCouleur() != Couleur.JOKER) {
                nb++;
            }
        }
        return nb + paquetTransport.taillePioche() + paquetTransport.tailleDefausse();
    }

    /** Avance dans la distribution initiale des 4 objectifs (garde au moins 2). */
    private void preparerProchainChoixInitial() {
        while (indexChoixInitial < joueurs.size()) {
            Joueur j = joueurs.get(indexChoixInitial);
            ArrayList<CarteObjectif> pioches = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                CarteObjectif co = paquetObjectifs.piocher();
                if (co != null) {
                    pioches.add(co);
                }
            }
            if (pioches.isEmpty()) {
                indexChoixInitial++;
                continue;
            }

            if (j instanceof JoueurIA) {
                // L'IA garde automatiquement les 2 objectifs les plus modestes (faciles)
                pioches.sort(Comparator.comparingInt(CarteObjectif::getValue));
                int aGarder = Math.min(2, pioches.size());
                for (int i = 0; i < pioches.size(); i++) {
                    if (i < aGarder) {
                        j.AjouterCO(pioches.get(i));
                    } else {
                        paquetObjectifs.remettreEnDessous(pioches.get(i));
                    }
                }
                indexChoixInitial++;
            } else {
                // Humain : attend sa sélection via validerChoixObjectifs()
                this.indexJoueurActif = indexChoixInitial;
                this.objectifsProposes = pioches;
                this.minObjectifsAGarder = Math.min(2, pioches.size());
                this.etatTour = EtatTour.CHOIX_OBJECTIFS;
                publierMessage(j.getName() + " : choisissez au moins " + minObjectifsAGarder + " objectifs de départ.");
                notifierMiseAJour();
                return;
            }
        }

        // Tous les joueurs ont choisi leurs objectifs initiaux : début de la partie !
        this.phaseInitialeObjectifs = false;
        this.objectifsProposes.clear();
        this.minObjectifsAGarder = 1;
        this.indexJoueurActif = 0;
        this.etatTour = EtatTour.ATTENTE_ACTION;
        publierMessage("La partie commence ! Tour de " + getJoueurActif().getName() + ".");
        notifierMiseAJour();
    }

    // =========================================================================
    // ACTION 1 : PIOCHER DES CARTES TRANSPORT
    // =========================================================================

    public boolean peutPiocherQuelquePart() {
        if (!paquetTransport.estVide()) {
            return true;
        }
        return existeCarteVisiblePrenable();
    }

    private boolean existeCarteVisiblePrenable() {
        for (CarteTransport c : cartesVisibles) {
            if (etatTour == EtatTour.ATTENTE_ACTION || c.getCouleur() != Couleur.JOKER) {
                return true;
            }
        }
        return false;
    }

    /** Pioche une carte face cachée depuis le paquet. */
    public boolean piocherDansPioche() {
        if (estTerminee || (etatTour != EtatTour.ATTENTE_ACTION && etatTour != EtatTour.PIOCHE_DEUXIEME_CARTE)) {
            return false;
        }
        CarteTransport carte = paquetTransport.piocher();
        if (carte == null) {
            publierMessage("La pioche et la défausse sont vides.");
            notifierMiseAJour();
            return false;
        }

        Joueur actif = getJoueurActif();
        actif.AjouterCT(carte);

        if (etatTour == EtatTour.ATTENTE_ACTION) {
            etatTour = EtatTour.PIOCHE_DEUXIEME_CARTE;
            if (!peutPiocherQuelquePart()) {
                publierMessage(actif.getName() + " a pioché " + nomCouleur(carte.getCouleur()) + " (plus de cartes disponibles).");
                terminerTour();
            } else {
                String msg = (actif instanceof JoueurIA)
                        ? actif.getName() + " a pioché une carte cachée."
                        : actif.getName() + " a pioché : " + nomCouleur(carte.getCouleur()) + ". Choisissez une 2e carte.";
                publierMessage(msg);
                notifierMiseAJour();
            }
        } else {
            String msg = (actif instanceof JoueurIA)
                    ? actif.getName() + " a pioché une 2e carte cachée."
                    : actif.getName() + " a pioché : " + nomCouleur(carte.getCouleur()) + ". Fin du tour.";
            publierMessage(msg);
            terminerTour();
        }
        return true;
    }

    /** Pioche l'une des 5 cartes face visible. */
    public boolean piocherCarteVisible(int index) {
        if (estTerminee || (etatTour != EtatTour.ATTENTE_ACTION && etatTour != EtatTour.PIOCHE_DEUXIEME_CARTE)) {
            return false;
        }
        if (index < 0 || index >= cartesVisibles.size()) {
            return false;
        }

        CarteTransport carte = cartesVisibles.get(index);
        if (etatTour == EtatTour.PIOCHE_DEUXIEME_CARTE && carte.getCouleur() == Couleur.JOKER) {
            publierMessage("Interdit : vous ne pouvez pas prendre un Joker visible en 2e carte.");
            notifierMiseAJour();
            return false;
        }

        Joueur actif = getJoueurActif();
        actif.AjouterCT(carte);

        // Remplacement immédiat par une carte du dessus de la pioche
        CarteTransport nouvelle = paquetTransport.piocher();
        if (nouvelle != null) {
            cartesVisibles.set(index, nouvelle);
        } else {
            cartesVisibles.remove(index);
        }
        verifierReinitialisationJokers();

        if (carte.getCouleur() == Couleur.JOKER) {
            publierMessage(actif.getName() + " a pris un Joker visible : fin du tour !");
            terminerTour();
        } else if (etatTour == EtatTour.ATTENTE_ACTION) {
            etatTour = EtatTour.PIOCHE_DEUXIEME_CARTE;
            if (!peutPiocherQuelquePart()) {
                publierMessage(actif.getName() + " a pris " + nomCouleur(carte.getCouleur()) + " (plus de cartes disponibles).");
                terminerTour();
            } else {
                publierMessage(actif.getName() + " a pris " + nomCouleur(carte.getCouleur()) + ". Choisissez une 2e carte.");
                notifierMiseAJour();
            }
        } else {
            publierMessage(actif.getName() + " a pris " + nomCouleur(carte.getCouleur()) + ". Fin du tour.");
            terminerTour();
        }
        return true;
    }

    // =========================================================================
    // ACTION 2 : PRENDRE UNE ROUTE
    // =========================================================================

    /** Vérifie si le joueur respecte la règle d'accès (disponibilité + pas les 2 voies d'une double route). */
    public boolean estRouteAccessiblePour(Joueur joueur, Route route) {
        if (joueur == null || route == null) {
            return false;
        }
        if (!route.estDisponible(joueurs.size())) {
            return false;
        }
        // Règle officielle : un même joueur ne peut jamais prendre les deux voies d'une route double
        if (route.estDouble() && route.getVoieParallele().getProprietaire() == joueur) {
            return false;
        }
        return joueur.getNavette() >= route.getLongueur();
    }

    /** Retourne true si le joueur peut payer cette route avec au moins une combinaison couleur/jokers. */
    public boolean peutPayerRoute(Joueur joueur, Route route) {
        if (!estRouteAccessiblePour(joueur, route)) {
            return false;
        }
        for (Couleur c : Couleur.values()) {
            if (c == Couleur.GRIS || c == Couleur.JOKER) {
                continue;
            }
            if (route.getCouleur() != Couleur.GRIS && c != route.getCouleur()) {
                continue;
            }
            if (!optionsJokersPour(joueur, route, c).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Liste les nombres de Jokers valides pour acheter une route avec une couleur donnée. */
    public List<Integer> optionsJokersPour(Joueur joueur, Route route, Couleur couleurChoisie) {
        List<Integer> options = new ArrayList<>();
        if (!estRouteAccessiblePour(joueur, route)) {
            return options;
        }
        for (int nbJoker = 0; nbJoker <= route.getLongueur(); nbJoker++) {
            if (joueur.peutAcheterRoute(route, nbJoker, joueurs.size(), couleurChoisie)) {
                options.add(nbJoker);
            }
        }
        return options;
    }

    /** Liste les couleurs de paiement possibles pour acheter une route (utile pour les routes grises). */
    public List<Couleur> couleursPaiementPossibles(Joueur joueur, Route route) {
        List<Couleur> result = new ArrayList<>();
        if (!estRouteAccessiblePour(joueur, route)) {
            return result;
        }
        for (Couleur c : Couleur.values()) {
            if (c == Couleur.GRIS || c == Couleur.JOKER) {
                continue;
            }
            if (route.getCouleur() != Couleur.GRIS && c != route.getCouleur()) {
                continue;
            }
            if (!optionsJokersPour(joueur, route, c).isEmpty()) {
                result.add(c);
            }
        }
        return result;
    }

    /** Achète une route pendant le tour du joueur actif. */
    public boolean acheterRoute(Route route, int nbJoker, Couleur couleurChoisie) {
        if (estTerminee || etatTour != EtatTour.ATTENTE_ACTION) {
            return false;
        }
        Joueur actif = getJoueurActif();
        if (!estRouteAccessiblePour(actif, route)) {
            publierMessage("Cette route n'est pas disponible pour vous.");
            notifierMiseAJour();
            return false;
        }

        boolean ok = actif.acheterRoute(route, nbJoker, joueurs.size(), couleurChoisie, paquetTransport);
        if (!ok) {
            publierMessage("Cartes insuffisantes pour prendre cette route.");
            notifierMiseAJour();
            return false;
        }

        int pts = pointsRoute(route.getLongueur());
        actif.setScore(actif.getScore() + pts);
        this.derniereRoutePrise = route;
        String detailJoker = nbJoker > 0 ? " (avec " + nbJoker + " Joker)" : "";
        publierMessage(actif.getName() + " a pris " + route.getStationA().getNom()
                + " ↔ " + route.getStationB().getNom()
                + " (+" + pts + " pts" + detailJoker + ").");
        terminerTour();
        return true;
    }

    // =========================================================================
    // ACTION 3 : REPRENDRE DES OBJECTIFS
    // =========================================================================

    public boolean peutPiocherObjectifs() {
        return !estTerminee && etatTour == EtatTour.ATTENTE_ACTION && !paquetObjectifs.estVide();
    }

    public boolean demanderObjectifs() {
        if (!peutPiocherObjectifs()) {
            publierMessage("Aucun objectif disponible dans le paquet.");
            notifierMiseAJour();
            return false;
        }
        objectifsProposes.clear();
        for (int i = 0; i < 3; i++) {
            CarteObjectif co = paquetObjectifs.piocher();
            if (co != null) {
                objectifsProposes.add(co);
            }
        }
        if (objectifsProposes.isEmpty()) {
            return false;
        }
        this.minObjectifsAGarder = 1;
        this.etatTour = EtatTour.CHOIX_OBJECTIFS;
        publierMessage(getJoueurActif().getName() + " : gardez au moins 1 objectif.");
        notifierMiseAJour();
        return true;
    }

    /** Valide les objectifs gardés (au moins minObjectifsAGarder) et replace les autres sous le paquet. */
    public boolean validerChoixObjectifs(List<CarteObjectif> gardes) {
        if (etatTour != EtatTour.CHOIX_OBJECTIFS || gardes == null) {
            return false;
        }
        if (gardes.size() < minObjectifsAGarder) {
            publierMessage("Vous devez conserver au moins " + minObjectifsAGarder + " objectif(s).");
            notifierMiseAJour();
            return false;
        }

        Joueur actif = getJoueurActif();
        int nbGardes = 0;
        for (CarteObjectif co : objectifsProposes) {
            if (gardes.contains(co)) {
                actif.AjouterCO(co);
                nbGardes++;
            } else {
                paquetObjectifs.remettreEnDessous(co);
            }
        }
        objectifsProposes.clear();

        if (phaseInitialeObjectifs) {
            indexChoixInitial++;
            preparerProchainChoixInitial();
        } else {
            publierMessage(actif.getName() + " a conservé " + nbGardes + " objectif(s).");
            terminerTour();
        }
        return true;
    }

    // =========================================================================
    // TOUR DE L'IA
    // =========================================================================

    /** Joue un tour complet pour le joueur IA actif en respectant toutes les règles. */
    public void jouerTourIA() {
        if (estTerminee || !(getJoueurActif() instanceof JoueurIA) || etatTour != EtatTour.ATTENTE_ACTION) {
            return;
        }
        JoueurIA ia = (JoueurIA) getJoueurActif();

        // 1. Chercher la meilleure route achetable (plus longue d'abord)
        Route meilleureRoute = null;
        Couleur meilleureCouleur = null;
        int meilleurNbJoker = 0;
        int meilleurScoreInteret = -1;

        for (Route r : routes) {
            List<Couleur> couleurs = couleursPaiementPossibles(ia, r);
            if (!couleurs.isEmpty()) {
                Couleur c = couleurs.get(0);
                // Préférer une couleur normale qui minimise l'usage de Jokers
                int minJoker = Integer.MAX_VALUE;
                for (Couleur candidate : couleurs) {
                    List<Integer> jokers = optionsJokersPour(ia, r, candidate);
                    if (!jokers.isEmpty() && jokers.get(0) < minJoker) {
                        minJoker = jokers.get(0);
                        c = candidate;
                    }
                }
                int interet = r.getLongueur() * 10 - minJoker * 3;
                if (interet > meilleurScoreInteret) {
                    meilleurScoreInteret = interet;
                    meilleureRoute = r;
                    meilleureCouleur = c;
                    meilleurNbJoker = minJoker;
                }
            }
        }

        if (meilleureRoute != null) {
            int pts = pointsRoute(meilleureRoute.getLongueur());
            int nbCouleur = meilleureRoute.getLongueur() - meilleurNbJoker;
            String paiement = (meilleurNbJoker > 0)
                    ? nbCouleur + " " + nomCouleur(meilleureCouleur) + " + " + meilleurNbJoker + " Joker"
                    : nbCouleur + " " + nomCouleur(meilleureCouleur);
            boolean dernierAvant = dernierTourDeclenche;
            modeResumeIA = true;
            boolean ok;
            try {
                ok = acheterRoute(meilleureRoute, meilleurNbJoker, meilleureCouleur);
            } finally {
                modeResumeIA = false;
            }
            if (ok) {
                String alerteDernier = (!dernierAvant && dernierTourDeclenche)
                        ? " — DERNIER TOUR ! (" + ia.getNavette() + " navette(s) restante(s))"
                        : "";
                publierActionIA(ia, ia.getName() + " a pris la route "
                        + meilleureRoute.getStationA().getNom() + " ↔ " + meilleureRoute.getStationB().getNom()
                        + " (" + paiement + ", +" + pts + " pts)." + alerteDernier);
                notifierMiseAJour();
            }
            return;
        }

        // 2. Sinon, piocher 2 cartes transport (privilégier une carte visible non-joker aléatoire ou pioche)
        if (peutPiocherQuelquePart()) {
            List<String> detailsPioche = new ArrayList<>();
            boolean resetJokers = false;
            int gardeFou = 0;
            modeResumeIA = true;
            try {
                while (!estTerminee && (etatTour == EtatTour.ATTENTE_ACTION || etatTour == EtatTour.PIOCHE_DEUXIEME_CARTE) && gardeFou < 3) {
                    gardeFou++;
                    boolean aPioche = false;
                    int jokersAvant = compterJokersVisibles();

                    if (etatTour == EtatTour.ATTENTE_ACTION && !cartesVisibles.isEmpty() && Math.random() < 0.6) {
                        List<Integer> indicesNonJoker = new ArrayList<>();
                        for (int i = 0; i < cartesVisibles.size(); i++) {
                            if (cartesVisibles.get(i).getCouleur() != Couleur.JOKER) {
                                indicesNonJoker.add(i);
                            }
                        }
                        if (!indicesNonJoker.isEmpty()) {
                            Collections.shuffle(indicesNonJoker);
                            int idx = indicesNonJoker.get(0);
                            Couleur c = cartesVisibles.get(idx).getCouleur();
                            aPioche = piocherCarteVisible(idx);
                            if (aPioche) {
                                detailsPioche.add("1 " + nomCouleur(c) + " visible");
                            }
                        }
                    }
                    if (!aPioche && !paquetTransport.estVide()) {
                        aPioche = piocherDansPioche();
                        if (aPioche) {
                            detailsPioche.add("1 carte cachée");
                        }
                    }
                    if (!aPioche) {
                        for (int i = 0; i < cartesVisibles.size(); i++) {
                            Couleur c = cartesVisibles.get(i).getCouleur();
                            if (etatTour == EtatTour.ATTENTE_ACTION || c != Couleur.JOKER) {
                                aPioche = piocherCarteVisible(i);
                                if (aPioche) {
                                    detailsPioche.add(c == Couleur.JOKER
                                            ? "1 Joker visible"
                                            : "1 " + nomCouleur(c) + " visible");
                                    break;
                                }
                            }
                        }
                    }
                    if (jokersAvant >= 3 && compterJokersVisibles() < 3) {
                        resetJokers = true;
                    }
                    if (!aPioche || getJoueurActif() != ia) {
                        break;
                    }
                }
            } finally {
                modeResumeIA = false;
            }
            if (!detailsPioche.isEmpty()) {
                String resume = ia.getName() + " a pioché : " + String.join(" et ", detailsPioche)
                        + (resetJokers ? " (marché renouvelé)." : ".");
                publierActionIA(ia, resume);
                notifierMiseAJour();
            }
            return;
        }

        // 3. Dernier recours : prendre un objectif si possible, sinon passer
        if (peutPiocherObjectifs()) {
            modeResumeIA = true;
            try {
                demanderObjectifs();
                if (!objectifsProposes.isEmpty()) {
                    objectifsProposes.sort(Comparator.comparingInt(CarteObjectif::getValue));
                    validerChoixObjectifs(List.of(objectifsProposes.get(0)));
                }
            } finally {
                modeResumeIA = false;
            }
            publierActionIA(ia, ia.getName() + " a pioché 1 nouvel objectif.");
            notifierMiseAJour();
        } else {
            publierActionIA(ia, ia.getName() + " a passé son tour (aucune action possible).");
            terminerTour();
        }
    }

    // =========================================================================
    // ENCHAÎNEMENT DES TOURS & FIN DE PARTIE
    // =========================================================================

    private void terminerTour() {
        Joueur actif = getJoueurActif();

        // Aucune route disponible pour personne : fin immédiate
        if (aucuneRouteDisponiblePourTous()) {
            cloturerPartie();
            return;
        }

        // Règle officielle du dernier tour : <= 2 navettes après avoir joué
        if (!dernierTourDeclenche && actif.getNavette() <= 2) {
            dernierTourDeclenche = true;
            toursRestantsDernierTour = joueurs.size();
            publierMessage("Dernier tour ! " + actif.getName() + " n'a plus que "
                    + actif.getNavette() + " navette(s). Chacun joue une dernière fois.");
        } else if (dernierTourDeclenche) {
            toursRestantsDernierTour--;
            if (toursRestantsDernierTour <= 0) {
                cloturerPartie();
                return;
            }
        }

        // Passer au joueur suivant
        indexJoueurActif = (indexJoueurActif + 1) % joueurs.size();
        etatTour = EtatTour.ATTENTE_ACTION;
        notifierMiseAJour();
    }

    private boolean aucuneRouteDisponiblePourTous() {
        for (Route r : routes) {
            for (Joueur j : joueurs) {
                if (estRouteAccessiblePour(j, r)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void cloturerPartie() {
        this.estTerminee = true;
        this.etatTour = EtatTour.FIN_PARTIE;
        this.classementFinal.clear();
        this.vainqueurs.clear();

        // 1. Plus long chemin continu (DFS via GestionnaireReseau)
        int recordChemin = 0;
        for (Joueur j : joueurs) {
            int chemin = GestionnaireReseau.plusLongCheminJoueur(j);
            if (chemin > recordChemin) {
                recordChemin = chemin;
            }
        }

        // 2. Calcul complet des scores
        for (Joueur j : joueurs) {
            int ptsRoutes = 0;
            for (Route r : j.getRoutesPossedes()) {
                ptsRoutes += pointsRoute(r.getLongueur());
            }

            int ptsObj = 0;
            int nbReussis = 0;
            int nbEchoues = 0;
            for (CarteObjectif o : j.getObjectives()) {
                if (GestionnaireReseau.estObjectifValide(o, j)) {
                    o.setValider();
                    ptsObj += o.getValue();
                    nbReussis++;
                } else {
                    ptsObj -= o.getValue();
                    nbEchoues++;
                }
            }

            int chemin = GestionnaireReseau.plusLongCheminJoueur(j);
            boolean aBonus = (recordChemin > 0 && chemin == recordChemin);
            int total = ptsRoutes + ptsObj + (aBonus ? BONUS_CHEMIN_LONG : 0);
            j.setScore(total);

            classementFinal.add(new ResultatJoueur(
                    j, ptsRoutes, ptsObj, nbReussis, nbEchoues, chemin, aBonus, total
            ));
        }

        // 3. Tri officiel avec départage des égalités
        classementFinal.sort((a, b) -> {
            if (b.scoreTotal != a.scoreTotal) {
                return Integer.compare(b.scoreTotal, a.scoreTotal);
            }
            if (b.nbObjectifsReussis != a.nbObjectifsReussis) {
                return Integer.compare(b.nbObjectifsReussis, a.nbObjectifsReussis);
            }
            return Boolean.compare(b.aBonusChemin, a.aBonusChemin);
        });

        // 4. Ex-aequo éventuels au sommet
        if (!classementFinal.isEmpty()) {
            ResultatJoueur top = classementFinal.get(0);
            for (ResultatJoueur r : classementFinal) {
                if (r.scoreTotal == top.scoreTotal
                        && r.nbObjectifsReussis == top.nbObjectifsReussis
                        && r.aBonusChemin == top.aBonusChemin) {
                    vainqueurs.add(r.joueur);
                }
            }
        }

        publierMessage("Partie terminée !");
        notifierMiseAJour();
    }

    // =========================================================================
    // UTILITAIRES & GETTERS
    // =========================================================================

    public static int pointsRoute(int longueur) {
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

    public static String nomCouleur(Couleur c) {
        switch (c) {
            case ROUGE: return "Rouge";
            case BLEU: return "Bleu";
            case VERT: return "Vert";
            case JAUNE: return "Jaune";
            case ORANGE: return "Orange";
            case VIOLET: return "Violet";
            case NOIR: return "Noir";
            case BLANC: return "Blanc";
            case GRIS: return "Gris";
            case JOKER: return "Joker";
            default: return c.name();
        }
    }

    public Plateau getPlateau() { return plateau; }
    public List<Joueur> getJoueurs() { return joueurs; }
    public List<StationCampus> getStations() { return stations; }
    public List<Route> getRoutes() { return routes; }
    public List<CarteTransport> getCartesVisibles() { return cartesVisibles; }
    public int getIndexJoueurActif() { return indexJoueurActif; }
    public Joueur getJoueurActif() { return joueurs.get(indexJoueurActif); }
    public EtatTour getEtatTour() { return etatTour; }
    public List<CarteObjectif> getObjectifsProposes() { return objectifsProposes; }
    public int getMinObjectifsAGarder() { return minObjectifsAGarder; }
    public boolean isDernierTourDeclenche() { return dernierTourDeclenche; }
    public boolean isEstTerminee() { return estTerminee; }
    public boolean isPhaseInitialeObjectifs() { return phaseInitialeObjectifs; }
    public int getTaillePiocheTransport() { return paquetTransport.taillePioche(); }
    public int getTailleDefausseTransport() { return paquetTransport.tailleDefausse(); }
    public int getTaillePiocheObjectifs() { return paquetObjectifs.taillePioche(); }
    public String getDernierMessage() { return dernierMessage; }
    public List<String> getHistoriqueActions() { return historiqueActions; }
    public Route getDerniereRoutePrise() { return derniereRoutePrise; }
    public String getDernierResumeIA() { return dernierResumeIA; }
    public int getIndexDerniereIA() { return indexDerniereIA; }
    public List<ResultatJoueur> getClassementFinal() { return classementFinal; }
    public List<Joueur> getVainqueurs() { return vainqueurs; }

    /** Retourne une étiquette courte et unique (1 à 2 caractères) pour identifier un joueur sur la carte. */
    public static String etiquetteJoueur(List<Joueur> joueurs, int index) {
        if (joueurs == null || index < 0 || index >= joueurs.size()) {
            return "?";
        }
        Joueur j = joueurs.get(index);
        String nom = j.getName().trim();
        if (nom.isEmpty()) {
            return "J" + (index + 1);
        }
        String[] mots = nom.split("\\s+");
        String base;
        if (mots.length >= 2) {
            base = ("" + mots[0].charAt(0) + mots[1].charAt(0)).toUpperCase();
        } else if (nom.length() >= 2) {
            base = nom.substring(0, 2).toUpperCase();
        } else {
            base = nom.substring(0, 1).toUpperCase();
        }
        // En cas de doublon d'initiales (ex: Bot 1 / Bot 2), utiliser la 1re lettre + numéro
        for (int i = 0; i < joueurs.size(); i++) {
            if (i == index) continue;
            String autreNom = joueurs.get(i).getName().trim();
            String[] autreMots = autreNom.split("\\s+");
            String autreBase;
            if (autreMots.length >= 2) {
                autreBase = ("" + autreMots[0].charAt(0) + autreMots[1].charAt(0)).toUpperCase();
            } else if (autreNom.length() >= 2) {
                autreBase = autreNom.substring(0, 2).toUpperCase();
            } else if (!autreNom.isEmpty()) {
                autreBase = autreNom.substring(0, 1).toUpperCase();
            } else {
                autreBase = "J" + (i + 1);
            }
            if (base.equals(autreBase)) {
                return ("" + nom.charAt(0)).toUpperCase() + (index + 1);
            }
        }
        return base;
    }
}
