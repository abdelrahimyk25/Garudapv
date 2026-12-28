import java.awt.Color;

/** Palette de couleurs partagée pour l'interface graphique Swing. */
public final class CouleursUI {

    public static final Color FOND_PLATEAU = new Color(244, 240, 232);
    public static final Color FOND_PANNEAU = new Color(250, 249, 246);
    public static final Color FOND_BARRE = new Color(235, 231, 222);
    public static final Color BORDURE = new Color(205, 199, 188);
    public static final Color TEXTE = new Color(36, 40, 46);
    public static final Color TEXTE_DISCRET = new Color(102, 108, 118);
    public static final Color VERT_VALIDE = new Color(34, 139, 68);
    public static final Color ROUGE_ALERTE = new Color(192, 57, 43);

    // Couleurs distinctes des joueurs (jusqu'à 5)
    private static final Color[] COULEURS_JOUEURS = {
            new Color(30, 115, 190),   // Bleu
            new Color(205, 58, 50),    // Rouge
            new Color(42, 157, 86),    // Vert
            new Color(217, 138, 22),   // Ambre
            new Color(128, 74, 168)    // Violet
    };

    private CouleursUI() {}

    public static Color couleurJoueur(int index) {
        if (index < 0) {
            return Color.DARK_GRAY;
        }
        return COULEURS_JOUEURS[index % COULEURS_JOUEURS.length];
    }

    public static Color couleurCarte(Couleur c) {
        if (c == null) {
            return new Color(160, 165, 172);
        }
        switch (c) {
            case ROUGE:  return new Color(206, 56, 56);
            case BLEU:   return new Color(46, 120, 200);
            case VERT:   return new Color(56, 158, 86);
            case JAUNE:  return new Color(238, 196, 48);
            case ORANGE: return new Color(232, 124, 38);
            case VIOLET: return new Color(142, 82, 178);
            case NOIR:   return new Color(48, 52, 58);
            case BLANC:  return new Color(250, 250, 248);
            case GRIS:   return new Color(148, 154, 162);
            case JOKER:  return new Color(52, 68, 92);
            default:     return Color.GRAY;
        }
    }

    public static Color couleurTexteSur(Couleur c) {
        if (c == Couleur.JAUNE || c == Couleur.BLANC) {
            return new Color(36, 40, 46);
        }
        return Color.WHITE;
    }
}
