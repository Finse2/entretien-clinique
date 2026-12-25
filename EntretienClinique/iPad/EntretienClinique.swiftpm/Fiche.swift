import Foundation

enum Choix {
    static let suivi = [
        "HDJ M1", "HDJ M2", "HDJ M3",
        "premier entretien orienté par les professionnel(le)s du service",
        "entretien de suivi psychothérapeutique"
    ]
    static let humeur = [
        "Oui (symptomatologie dépressive observée)",
        "Non (aucune symptomatologie dépressive observée)"
    ]
    static let ouiNon = ["Oui", "Non"]
    static let associations = [
        "Un projet clair de passage à l'acte",
        "Des facteurs de protection",
        "Des antécédents de passage à l'acte",
        "Des moyens létaux à disposition",
        "Sans projet de passage à l'acte"
    ]
    static let axes = [
        "Le désespoir créatif", "Les valeurs", "Les actions engagées",
        "La défusion", "Le contact avec l'instant présent",
        "L'acceptation", "Le soi comme contexte"
    ]
}

struct Fiche: Equatable {
    var nom = ""
    var type = ""
    var demande = ""
    var humeur = ""
    var anxiete = ""
    var idees = ""
    var associations: Set<String> = []
    var complement = ""
    var remarque = ""
    var axes: Set<String> = []
    var travail = ""
    var tache = ""
    var rdv = ""
    var transmission = ""

    var contradictoire: Bool {
        associations.contains(Choix.associations[0]) &&
        associations.contains(Choix.associations[4])
    }

    // Aucun jugement clinique n'est calculé : seules les saisies apparaissent.
    func produire() -> String {
        let valeurs: [(String, String)] = [
            ("Nom / Prénom : ", nom),
            ("Type de suivi : ", type),
            ("Demande exprimée : ", demande),
            ("Humeur : ", humeur),
            ("Anxiété : ", anxiete),
            ("Idées suicidaires : ", idees),
            ("Éléments associés : ", Choix.associations.filter { associations.contains($0) }.joined(separator: " ; ")),
            ("Précisions concernant les idées suicidaires : ", complement),
            ("Remarque clinique complémentaire : ", remarque),
            ("Axes ACT abordés : ", Choix.axes.filter { axes.contains($0) }.joined(separator: " ; ")),
            ("Travail thérapeutique : ", travail),
            ("Tâche à domicile : ", tache),
            ("Programmation d'un nouveau RDV : ", rdv),
            ("Commentaire de fin / transmission : ", transmission)
        ]
        return valeurs.compactMap { etiquette, texte -> String? in
            let contenu = texte.split(whereSeparator: { $0.isWhitespace }).joined(separator: " ")
            guard let dernier = contenu.last else { return nil }
            let ponctuation = ".!?…".contains(dernier) ? "" : "."
            return etiquette + contenu + ponctuation
        }.joined(separator: " ")
    }
}
