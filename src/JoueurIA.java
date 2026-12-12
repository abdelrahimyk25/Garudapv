import java.util.*;

public class JoueurIA extends Joueur{
    //constructeur//
    public JoueurIA(String x , int nombrenavette){
        super(x , nombrenavette);
    
        
    }
    public void JouerTourIA(List<Route>touteslesroutes , Paquet<CarteTransport>pioche ){
            // si lia peut acheter une route elle achete//
        for ( Route r : touteslesroutes){
            if (r.getProprietaire() == null && this.peutAcheterRoute(r, 0,4)) {
                this.acheterRoute(r, 0, 4,pioche);
                return;
            }
            
        }
        // sinon elle pioche une seul carte 
        CarteTransport carte = pioche.piocher();
        if (carte != null) {
            this.AjouterCT(carte);
        }
    }
}

