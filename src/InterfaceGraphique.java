import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.List;

/** Point d'entrée de l'interface graphique Java Swing. */
public class InterfaceGraphique {

    public static void lancer() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // Conserve le Look & Feel par défaut si indisponible
            }

            List<Partie.ConfigJoueur> configs = FenetreJeu.demanderConfigurationJoueurs((javax.swing.JFrame) null);
            if (configs == null) {
                return;
            }
            Partie partie = new Partie(configs);
            FenetreJeu fenetre = new FenetreJeu(partie);
            fenetre.setVisible(true);
        });
    }

    public static void main(String[] args) {
        lancer();
    }
}
