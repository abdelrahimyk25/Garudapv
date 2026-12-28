public class Main {

    public static void main(String[] args) {
        if (args.length > 0 && "--console".equalsIgnoreCase(args[0])) {
            Moteurjeu moteur = new Moteurjeu();
            moteur.initialisationJoueur();
            moteur.lancerPartie();
        } else {
            InterfaceGraphique.lancer();
        }
    }
}
