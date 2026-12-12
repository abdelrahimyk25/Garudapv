import java.util.ArrayList;
import java.util.List;


public class Plateau {
    //creation des listes stations et routes 
    private ArrayList<StationCampus> stations ;
    private ArrayList<Route> routes;
    
    //constructeur qui ne prends rien en parametre 
    public Plateau(){

        this.stations = new ArrayList<>();
        this.routes = new ArrayList<>();

        StationCampus Belfort = new StationCampus("Belfort UTBM", 0, 0);
        StationCampus Sevenans = new StationCampus("Sevenans UTBM", 10, 5);
        StationCampus Montbeliard = new StationCampus("Montbeliard ", 5, 15);
        StationCampus GareTGV = new StationCampus("GareTGV", 10, 20);
        //ajoute de chaque stations a la liste stations 
        stations.add(Belfort);
        stations.add(Sevenans);
        stations.add(Montbeliard);
        stations.add(GareTGV);
        //ajoute de chaque route a la liste route 
        Route versbelfort = new Route(Belfort, GareTGV, 3, Couleur.ROUGE);
        Route versSevenans = new Route(Sevenans, GareTGV, 5, Couleur.VERT);
        Route versMontbeliard = new Route(Montbeliard, GareTGV, 2, Couleur.GRIS);
        Route versGareTGV = new Route(GareTGV, Belfort, 7, Couleur.BLEU);

        routes.add(versbelfort);
        routes.add(versSevenans);
        routes.add(versMontbeliard);
        routes.add(versGareTGV);
    
    }
    //getters et setters pour les classes moteur et joueur
    public List<StationCampus> geStationCampus(){
        return this.stations;
    }
    public List<Route> getRoutes(){
        return  this.routes;
    }

}
