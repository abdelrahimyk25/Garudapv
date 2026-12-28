import java.util.ArrayList;
import java.util.List;

public class Plateau {
    // Dimensions logiques du plateau pour l'affichage graphique
    public static final int LARGEUR_CARTE = 1000;
    public static final int HAUTEUR_CARTE = 620;

    // Listes des stations et routes
    private ArrayList<StationCampus> stations;
    private ArrayList<Route> routes;

    // Constructeur du réseau UTBM — Belfort & Montbéliard
    public Plateau() {
        this.stations = new ArrayList<>();
        this.routes = new ArrayList<>();

        // Stations principales (indices 0 à 3 conservés pour compatibilité avec Moteurjeu)
        StationCampus belfort = new StationCampus("Belfort UTBM", 340, 245);
        StationCampus sevenans = new StationCampus("Sevenans UTBM", 475, 365);
        StationCampus montbeliard = new StationCampus("Montbéliard", 415, 505);
        StationCampus gareTGV = new StationCampus("GareTGV", 710, 345);

        // Autres lieux emblématiques de l'univers Belfort / UTBM / Pays de Montbéliard
        StationCampus ballon = new StationCampus("Ballon d'Alsace", 470, 70);
        StationCampus valdoie = new StationCampus("Valdoie", 285, 140);
        StationCampus citadelle = new StationCampus("Citadelle", 645, 165);
        StationCampus gareBelfort = new StationCampus("Gare Belfort", 195, 315);
        StationCampus hericourt = new StationCampus("Héricourt", 155, 445);
        StationCampus delle = new StationCampus("Delle", 885, 330);
        StationCampus sochaux = new StationCampus("Sochaux", 690, 500);
        StationCampus audincourt = new StationCampus("Audincourt", 555, 560);

        stations.add(belfort);
        stations.add(sevenans);
        stations.add(montbeliard);
        stations.add(gareTGV);
        stations.add(ballon);
        stations.add(valdoie);
        stations.add(citadelle);
        stations.add(gareBelfort);
        stations.add(hericourt);
        stations.add(delle);
        stations.add(sochaux);
        stations.add(audincourt);

        // Routes simples (graphe planaire sans croisements, longueurs 1 à 4)
        routes.add(new Route(ballon, valdoie, 2, Couleur.VERT));
        routes.add(new Route(ballon, citadelle, 2, Couleur.BLANC));
        routes.add(new Route(valdoie, belfort, 1, Couleur.ROUGE));
        routes.add(new Route(valdoie, citadelle, 4, Couleur.JAUNE));
        routes.add(new Route(belfort, gareBelfort, 2, Couleur.GRIS));
        routes.add(new Route(belfort, citadelle, 3, Couleur.ORANGE));
        routes.add(new Route(gareBelfort, hericourt, 2, Couleur.NOIR));
        routes.add(new Route(gareBelfort, sevenans, 3, Couleur.GRIS));
        routes.add(new Route(citadelle, gareTGV, 2, Couleur.VIOLET));
        routes.add(new Route(citadelle, delle, 3, Couleur.NOIR));
        routes.add(new Route(hericourt, sevenans, 4, Couleur.VERT));
        routes.add(new Route(hericourt, montbeliard, 3, Couleur.ORANGE));
        routes.add(new Route(gareTGV, delle, 2, Couleur.BLEU));
        routes.add(new Route(gareTGV, sochaux, 2, Couleur.ROUGE));
        routes.add(new Route(delle, sochaux, 3, Couleur.VERT));
        routes.add(new Route(montbeliard, sochaux, 3, Couleur.VIOLET));
        routes.add(new Route(montbeliard, audincourt, 2, Couleur.BLEU));
        routes.add(new Route(sochaux, audincourt, 2, Couleur.BLANC));

        // 3 routes doubles (reliées via associerVoieParallele)
        ajouterRouteDouble(belfort, sevenans, 2, Couleur.BLEU, Couleur.ROUGE);
        ajouterRouteDouble(sevenans, gareTGV, 3, Couleur.GRIS, Couleur.JAUNE);
        ajouterRouteDouble(sevenans, montbeliard, 2, Couleur.BLANC, Couleur.NOIR);
    }

    private void ajouterRouteDouble(StationCampus a, StationCampus b, int longueur, Couleur c1, Couleur c2) {
        Route r1 = new Route(a, b, longueur, c1);
        Route r2 = new Route(a, b, longueur, c2);
        r1.associerVoieParallele(r2);
        routes.add(r1);
        routes.add(r2);
    }

    /**
     * Crée le paquet initial de cartes objectif adaptées à la carte UTBM / Belfort.
     */
    public Paquet<CarteObjectif> creerPaquetObjectifs() {
        Paquet<CarteObjectif> paquet = new Paquet<>();

        StationCampus belfort = trouverStation("Belfort UTBM");
        StationCampus sevenans = trouverStation("Sevenans UTBM");
        StationCampus montbeliard = trouverStation("Montbéliard");
        StationCampus gareTGV = trouverStation("GareTGV");
        StationCampus ballon = trouverStation("Ballon d'Alsace");
        StationCampus valdoie = trouverStation("Valdoie");
        StationCampus citadelle = trouverStation("Citadelle");
        StationCampus gareBelfort = trouverStation("Gare Belfort");
        StationCampus hericourt = trouverStation("Héricourt");
        StationCampus delle = trouverStation("Delle");
        StationCampus sochaux = trouverStation("Sochaux");
        StationCampus audincourt = trouverStation("Audincourt");

        paquet.AjouterCarte(new CarteObjectif("Belfort UTBM → Montbéliard", belfort, montbeliard, 6));
        paquet.AjouterCarte(new CarteObjectif("Sevenans UTBM → GareTGV", sevenans, gareTGV, 4));
        paquet.AjouterCarte(new CarteObjectif("Ballon d'Alsace → Audincourt", ballon, audincourt, 11));
        paquet.AjouterCarte(new CarteObjectif("Ballon d'Alsace → Montbéliard", ballon, montbeliard, 9));
        paquet.AjouterCarte(new CarteObjectif("Ballon d'Alsace → Sochaux", ballon, sochaux, 8));
        paquet.AjouterCarte(new CarteObjectif("Valdoie → Delle", valdoie, delle, 8));
        paquet.AjouterCarte(new CarteObjectif("Valdoie → Héricourt", valdoie, hericourt, 6));
        paquet.AjouterCarte(new CarteObjectif("Belfort UTBM → Delle", belfort, delle, 7));
        paquet.AjouterCarte(new CarteObjectif("Belfort UTBM → Sochaux", belfort, sochaux, 7));
        paquet.AjouterCarte(new CarteObjectif("Gare Belfort → GareTGV", gareBelfort, gareTGV, 6));
        paquet.AjouterCarte(new CarteObjectif("Gare Belfort → Delle", gareBelfort, delle, 9));
        paquet.AjouterCarte(new CarteObjectif("Citadelle → Héricourt", citadelle, hericourt, 7));
        paquet.AjouterCarte(new CarteObjectif("Citadelle → Audincourt", citadelle, audincourt, 8));
        paquet.AjouterCarte(new CarteObjectif("Héricourt → Delle", hericourt, delle, 10));
        paquet.AjouterCarte(new CarteObjectif("Héricourt → Sochaux", hericourt, sochaux, 7));
        paquet.AjouterCarte(new CarteObjectif("GareTGV → Audincourt", gareTGV, audincourt, 5));

        paquet.melanger();
        return paquet;
    }

    public StationCampus trouverStation(String nom) {
        for (StationCampus s : stations) {
            if (s.getNom().equals(nom)) {
                return s;
            }
        }
        return null;
    }

    // Getters existants conservés pour les classes moteur et joueur
    public List<StationCampus> geStationCampus() {
        return this.stations;
    }

    public List<Route> getRoutes() {
        return this.routes;
    }
}
