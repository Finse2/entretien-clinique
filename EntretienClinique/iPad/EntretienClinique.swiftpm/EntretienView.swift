import SwiftUI
import UIKit
import UniformTypeIdentifiers

struct EntretienView: View {
    @State private var fiche = Fiche()
    @State private var resultat = ""
    @State private var statut = "Renseignez le formulaire, puis touchez Générer."
    @State private var selection = 0
    @State private var alerte: TypeAlerte?
    private let accent = Color(red: 0.09, green: 0.42, blue: 0.45)

    private enum TypeAlerte: String, Identifiable {
        case contradiction, vide, reinitialiser
        var id: String { rawValue }
    }

    var body: some View {
        NavigationStack {
            ScrollViewReader { lecteur in
                GeometryReader { geometrie in
                    if geometrie.size.width >= 930 {
                        HStack(alignment: .top, spacing: 18) {
                            ScrollView {
                                formulaire
                                    .padding(.leading, 22)
                                    .padding(.vertical, 16)
                            }
                            .frame(width: geometrie.size.width * 0.55)
                            ScrollView {
                                sortie
                                    .padding(.trailing, 22)
                                    .padding(.vertical, 16)
                                    .id("resultat")
                            }
                            .frame(maxWidth: .infinity)
                        }
                    } else {
                        ScrollView {
                            VStack(alignment: .leading, spacing: 18) {
                                formulaire
                                sortie.id("resultat")
                            }
                            .padding(18)
                            .frame(maxWidth: 760)
                            .frame(maxWidth: .infinity)
                        }
                        .scrollDismissesKeyboard(.interactively)
                    }
                }
                .toolbar {
                    ToolbarItem(placement: .navigationBarTrailing) {
                        Button("Générer") {
                            if generer() {
                                withAnimation { lecteur.scrollTo("resultat", anchor: .top) }
                            }
                        }
                        .fontWeight(.semibold)
                    }
                }
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .navigationTitle("Entretien clinique / Suivi")
            .navigationBarTitleDisplayMode(.inline)
        }
        .tint(accent)
        .onChange(of: fiche) { _ in
            if !resultat.isEmpty {
                resultat = ""
                statut = "Formulaire modifié : générez à nouveau le paragraphe."
            }
        }
        .alert(item: $alerte) { type in
            switch type {
            case .contradiction:
                return Alert(title: Text("Sélections contradictoires"),
                             message: Text("Les options « Un projet clair de passage à l'acte » et « Sans projet de passage à l'acte » sont toutes deux cochées. Vérifiez la sélection."),
                             dismissButton: .default(Text("OK")))
            case .vide:
                return Alert(title: Text("Formulaire vide"),
                             message: Text("Renseignez au moins un champ."),
                             dismissButton: .default(Text("OK")))
            case .reinitialiser:
                return Alert(title: Text("Réinitialiser le formulaire ?"),
                             message: Text("Tous les champs et le paragraphe seront effacés. Le presse-papiers ne sera pas effacé."),
                             primaryButton: .destructive(Text("Effacer"), action: effacer),
                             secondaryButton: .cancel(Text("Annuler")))
            }
        }
    }

    private var formulaire: some View {
        VStack(alignment: .leading, spacing: 16) {
            Label("Formulaire local · Aucun enregistrement automatique", systemImage: "lock")
                .font(.footnote)
                .foregroundStyle(.secondary)
                .fixedSize(horizontal: false, vertical: true)

            Carte(titre: "Informations générales") {
                VStack(alignment: .leading, spacing: 6) {
                    Text("Nom / Prénom").font(.subheadline.weight(.semibold))
                    TextField("Nom / Prénom", text: $fiche.nom)
                        .textFieldStyle(.roundedBorder)
                        .textInputAutocapitalization(.words)
                        .autocorrectionDisabled()
                        .frame(minHeight: 44)
                        .accessibilityLabel("Nom / Prénom")
                }
                menu("Type de suivi", valeurs: Choix.suivi, valeur: $fiche.type)
                zone("Demande (motif / demande exprimée)", texte: $fiche.demande)
            }
            Carte(titre: "Évaluation clinique") {
                menu("Humeur", valeurs: Choix.humeur, valeur: $fiche.humeur)
                menu("Anxiété", valeurs: Choix.ouiNon, valeur: $fiche.anxiete)
                menu("Idées suicidaires", valeurs: Choix.ouiNon, valeur: $fiche.idees)
                cases("Éléments associés (multi-choix)", valeurs: Choix.associations, selection: $fiche.associations)
                zone("Complément (idées suicidaires / précisions)", texte: $fiche.complement)
                zone("Remarque complémentaire (entretien clinique)", texte: $fiche.remarque)
            }
            Carte(titre: "Travail thérapeutique") {
                cases("Axes ACT (multi-choix)", valeurs: Choix.axes, selection: $fiche.axes)
                zone("Commentaire (travail thérapeutique)", texte: $fiche.travail)
                menu("Tâche à domicile", valeurs: Choix.ouiNon, valeur: $fiche.tache)
                menu("Programmation d'un nouveau RDV", valeurs: Choix.ouiNon, valeur: $fiche.rdv)
                zone("Commentaire fin / transmission", texte: $fiche.transmission)
            }
        }
        .privacySensitive()
    }

    private var sortie: some View {
        Carte(titre: "Paragraphe final (à copier)") {
            Text("Vérifiez le texte avant de le copier dans le dossier clinique.")
                .font(.subheadline)
                .foregroundStyle(.secondary)
            TexteSelectionnable(texte: resultat, selection: selection)
                .frame(minHeight: 230, idealHeight: 300)
                .frame(height: 300)
                .background(Color(uiColor: .secondarySystemGroupedBackground))
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.secondary.opacity(0.25)))
                .clipShape(RoundedRectangle(cornerRadius: 10))
                .privacySensitive()
            Button {
                _ = generer()
            } label: {
                Label("Générer", systemImage: "doc.text")
                    .frame(maxWidth: .infinity, minHeight: 36)
            }
            .buttonStyle(.borderedProminent)
            HStack(spacing: 10) {
                Button {
                    if !resultat.isEmpty {
                        selection += 1
                        statut = "Paragraphe sélectionné."
                    }
                } label: {
                    Text("Sélectionner tout").frame(maxWidth: .infinity, minHeight: 36)
                }
                .buttonStyle(.bordered)
                .disabled(resultat.isEmpty)
                Button {
                    copier()
                } label: {
                    Label("Copier", systemImage: "doc.on.doc")
                        .frame(maxWidth: .infinity, minHeight: 36)
                }
                .buttonStyle(.bordered)
                .disabled(resultat.isEmpty)
            }
            Button(role: .destructive) {
                demanderEffacement()
            } label: {
                Text("Réinitialiser").frame(maxWidth: .infinity, minHeight: 32)
            }
            .buttonStyle(.borderless)
            Text(statut)
                .font(.footnote)
                .foregroundStyle(.secondary)
                .fixedSize(horizontal: false, vertical: true)
            Text("Si nécessaire : appui long dans le paragraphe → Sélectionner tout → Copier.")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private func menu(_ titre: String, valeurs: [String], valeur: Binding<String>) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(titre).font(.subheadline.weight(.semibold))
            Menu {
                Button("-- Sélectionner --") { valeur.wrappedValue = "" }
                ForEach(valeurs, id: \.self) { choix in
                    Button {
                        valeur.wrappedValue = choix
                    } label: {
                        if valeur.wrappedValue == choix {
                            Label(choix, systemImage: "checkmark")
                        } else {
                            Text(choix)
                        }
                    }
                }
            } label: {
                HStack(spacing: 10) {
                    Text(valeur.wrappedValue.isEmpty ? "-- Sélectionner --" : valeur.wrappedValue)
                        .foregroundStyle(valeur.wrappedValue.isEmpty ? Color.secondary : Color.primary)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)
                    Spacer(minLength: 4)
                    Image(systemName: "chevron.up.chevron.down")
                        .foregroundStyle(accent)
                        .font(.footnote.weight(.semibold))
                }
                .padding(.horizontal, 12)
                .frame(minHeight: 48)
                .padding(.vertical, 4)
                .background(Color(uiColor: .tertiarySystemFill), in: RoundedRectangle(cornerRadius: 10))
            }
            .accessibilityLabel(titre)
            .accessibilityValue(valeur.wrappedValue.isEmpty ? "Non renseigné" : valeur.wrappedValue)
        }
    }

    private func zone(_ titre: String, texte: Binding<String>) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(titre).font(.subheadline.weight(.semibold))
            TextEditor(text: texte)
                .frame(minHeight: 86)
                .scrollContentBackground(.hidden)
                .padding(6)
                .background(Color(uiColor: .tertiarySystemFill), in: RoundedRectangle(cornerRadius: 10))
                .accessibilityLabel(titre)
        }
    }

    private func cases(_ titre: String, valeurs: [String], selection: Binding<Set<String>>) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(titre).font(.subheadline.weight(.semibold))
            Text("Cochez ce qui s’applique.")
                .font(.footnote)
                .foregroundStyle(.secondary)
            ForEach(valeurs, id: \.self) { choix in
                let choisi = selection.wrappedValue.contains(choix)
                Button {
                    if choisi { selection.wrappedValue.remove(choix) }
                    else { selection.wrappedValue.insert(choix) }
                } label: {
                    HStack(alignment: .center, spacing: 12) {
                        Image(systemName: choisi ? "checkmark.square.fill" : "square")
                            .font(.title3)
                            .foregroundStyle(choisi ? accent : Color.secondary)
                        Text(choix)
                            .foregroundStyle(Color.primary)
                            .multilineTextAlignment(.leading)
                        Spacer(minLength: 0)
                    }
                    .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(choisi ? .isSelected : [])
                .accessibilityValue(choisi ? "Coché" : "Non coché")
            }
        }
    }

    @discardableResult
    private func generer() -> Bool {
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
        if fiche.contradictoire {
            resultat = ""
            statut = "Vérifiez les éléments associés."
            alerte = .contradiction
            return false
        }
        let texte = fiche.produire()
        guard !texte.isEmpty else {
            resultat = ""
            statut = "Renseignez au moins un champ."
            alerte = .vide
            return false
        }
        resultat = texte
        statut = "Paragraphe généré. Vérifiez le contenu avant de le copier."
        return true
    }

    private func copier() {
        guard !resultat.isEmpty else { return }
        // Uniquement le presse-papiers local de cet appareil (pas Universal Clipboard).
        UIPasteboard.general.setItems(
            [[UTType.plainText.identifier: resultat]],
            options: [.localOnly: true]
        )
        statut = "Paragraphe copié dans le presse-papiers local."
    }

    private func demanderEffacement() {
        if fiche == Fiche() && resultat.isEmpty { effacer() }
        else { alerte = .reinitialiser }
    }

    private func effacer() {
        fiche = Fiche()
        resultat = ""
        statut = "Formulaire réinitialisé."
    }
}

private struct Carte<Content: View>: View {
    let titre: String
    let contenu: Content
    init(titre: String, @ViewBuilder contenu: () -> Content) {
        self.titre = titre
        self.contenu = contenu()
    }
    var body: some View {
        VStack(alignment: .leading, spacing: 15) {
            Text(titre)
                .font(.headline)
                .foregroundStyle(Color(red: 0.09, green: 0.42, blue: 0.45))
                .accessibilityAddTraits(.isHeader)
            contenu
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(17)
        .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 15))
    }
}

private struct TexteSelectionnable: UIViewRepresentable {
    let texte: String
    let selection: Int

    final class Coordinator { var derniereSelection = 0 }
    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> UITextView {
        let vue = UITextView()
        vue.isEditable = false
        vue.isSelectable = true
        vue.alwaysBounceVertical = true
        vue.backgroundColor = .clear
        vue.font = .preferredFont(forTextStyle: .body)
        vue.adjustsFontForContentSizeCategory = true
        vue.textColor = .label
        vue.textContainerInset = UIEdgeInsets(top: 12, left: 10, bottom: 12, right: 10)
        vue.accessibilityLabel = "Paragraphe final"
        return vue
    }

    func updateUIView(_ uiView: UITextView, context: Context) {
        if uiView.text != texte {
            uiView.text = texte
            uiView.setContentOffset(.zero, animated: false)
        }
        if context.coordinator.derniereSelection != selection {
            context.coordinator.derniereSelection = selection
            if !texte.isEmpty {
                uiView.becomeFirstResponder()
                uiView.selectedRange = NSRange(location: 0, length: (texte as NSString).length)
                uiView.scrollRangeToVisible(uiView.selectedRange)
            }
        }
    }
}
