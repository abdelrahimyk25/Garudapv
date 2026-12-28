public enum EtatTour {
    ATTENTE_ACTION,         // Début du tour : le joueur doit choisir une des 3 actions
    PIOCHE_DEUXIEME_CARTE,  // Le joueur a pioché 1 carte normale, il doit piocher la 2e
    CHOIX_OBJECTIFS,        // Le joueur a pioché 3 objectifs, il doit en garder au moins 1
    FIN_PARTIE              // La partie est terminée, plus aucune action possible
}
