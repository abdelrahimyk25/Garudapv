import java.util.ArrayList;


public class Joueur {
    private String name;
    private ArrayList<CarteObjectif> objectives;
    private ArrayList<CarteTransport> hand;
    private int navetteRestaunts;
    private int score;
    private ArrayList<Route> routesPossedes;


    public Joueur(String x, int nombrenavette){
        this.name = x;
        this.objectives = new ArrayList<>();
        this.hand = new ArrayList<>();
        this.navetteRestaunts = nombrenavette;
        this.score = 0;
        this.routesPossedes = new ArrayList<>();
    }

    public String getName(){
        return this.name;
    }

    public ArrayList<CarteObjectif> getObjectives(){
        return this.objectives;
    }

    public ArrayList<CarteTransport> getHand(){
        return this.hand;
    }

    public int getNavette(){
        return this.navetteRestaunts;
    }

    public int getScore(){
        return this.score;
    }

    public ArrayList<Route>getRoutesPossedes(){
        return this.routesPossedes;
    }

    //une fonction pour aider prendre le decision pour peut acheter au fonction de nombre des carte de tel couleur
    public int compteCarte(Couleur color){
        int i = 0;
        int compteur = 0;

        while (i < this.hand.size()){
            if (hand.get(i).getCouleur() == color){
                compteur++;

            }
                i++;
            }
            return compteur;
        }
    


     // fonction pour ajouter une carte de transport a la main de joueur
    public void AjouterCT(CarteTransport carte){
        this.getHand().add(carte);
    }

     // fonction pour ajouter une carte d'objectif a la main de joueur
     public void AjouterCO(CarteObjectif carte){
        this.getObjectives().add(carte);

     }

     // Fonction pour determiner si un joueur peut acheter une route ou pas (a modifier pour que il traite le joker comme optionelle)
     public boolean peutAcheterRoute(Route route, int nbjoker, int nombreJoueurs, Couleur color_choisi){
         Couleur payante = couleurDePaiement(route, color_choisi);
         int nbCouleur = route.getLongueur() - nbjoker;

         return payante != null && payante != Couleur.GRIS && payante != Couleur.JOKER
         && route.estDisponible(nombreJoueurs) && nbjoker >= 0 && nbCouleur >= 0 
         && compteCarte(Couleur.JOKER) >= nbjoker && compteCarte(payante) >= nbCouleur
         && this.navetteRestaunts >= route.getLongueur();
     }

     public boolean peutAcheterRoute(Route route, int nbJoker, int nombreJoueurs){
        return peutAcheterRoute(route, nbJoker, nombreJoueurs, route.getCouleur());
     }

     // Function pour retirer des cartes

     private void retirerCartes(Couleur couleur, int n, Paquet<CarteTransport> paquet){

        int i = 0;
        while (n > 0 && i < hand.size()){
            if (hand.get(i).getCouleur() == couleur){
                paquet.defausse(hand.remove(i));
                n--;
            }else{
                i++;
            }
        }
     }

    // Fonction pour acheter une route
    public boolean acheterRoute(Route route , int nbJoker, int nombreJoueurs, Couleur 
        couleur_choisi, Paquet<CarteTransport> paquet){
            if (!peutAcheterRoute(route, nbJoker, nombreJoueurs, couleur_choisi)){
                return false;
            }

        Couleur payante = couleurDePaiement(route, couleur_choisi);
        retirerCartes(payante,route.getLongueur()- nbJoker, paquet);
        retirerCartes(Couleur.JOKER, nbJoker, paquet);
        this.navetteRestaunts -= route.getLongueur();
        route.prendre(this,nombreJoueurs);
        routesPossedes.add(route);
        return true;

        }
    // la meme fonction mais plus facile a utiliser
    public boolean acheterRoute(Route route, int nbJoker, int nombreJoueurs, Paquet<CarteTransport> paquet){
        return acheterRoute(route, nbJoker, nombreJoueurs, route.getCouleur(), paquet);
    }
    

     // Fonction pour verifier si l'objective est completé ou pas

     public boolean verifierOB(){
        return true;
     }

     // Fonction pour calculer le score

      public int calculateScore(){
          
        return 1;
      }

     // Fonction helper pour decider le color choisi pour payer des routes gris

     private Couleur couleurDePaiement(Route route, Couleur color_choisi){
        if (route.getCouleur() != Couleur.GRIS){
            return route.getCouleur();
        }
        return color_choisi;
     }
    }




