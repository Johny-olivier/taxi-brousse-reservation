package com.brousse.service;

import com.brousse.model.*;
import com.brousse.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class PaiementService {

    @Autowired private PaiementRepository paiementRepository;
    @Autowired private CommandeRepository commandeRepository;
    @Autowired private MethodePaiementRepository methodePaiementRepository;

    @Autowired private PaiementStatutRepository paiementStatutRepository;
    @Autowired private StatutPaiementRepository statutPaiementRepository;

    @Autowired private DetailsCommandeRepository detailsCommandeRepository;
    @Autowired private BilletRepository billetRepository;

    @Autowired private CommandeService commandeService;

    /**
     * Enregistre un paiement sur une commande.
     * Règle:
     * - si total payé après paiement < acompte minimum => on annule la commande (libère billets)
     * - sinon on garde, et si complet => billets "paye"
     */
    public Paiement payerCommande(Integer idCommande, BigDecimal montant, Integer idMethodePaiement) {

        if (idCommande == null) throw new IllegalArgumentException("Commande obligatoire.");
        if (idMethodePaiement == null) throw new IllegalArgumentException("Méthode de paiement obligatoire.");
        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Montant invalide.");
        }

        Commande cmd = commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));

        // Optionnel: empêcher paiement sur commande annulée
        if ("annulee".equalsIgnoreCase(cmd.getStatut())) {
            throw new IllegalStateException("Impossible de payer : commande annulée.");
        }

        MethodePaiement mp = methodePaiementRepository.findById(idMethodePaiement)
                .orElseThrow(() -> new IllegalArgumentException("Méthode de paiement introuvable."));

        // 1) enregistrer le paiement
        Paiement p = new Paiement();
        p.setCommande(cmd);
        p.setMethodePaiement(mp);
        p.setMontant(montant);
        p.setDatePaiement(LocalDateTime.now());
        p = paiementRepository.save(p);

        // 2) recalculer total payé et valider acompte
        BigDecimal montantPaye = commandeService.totalPaye(idCommande);
        BigDecimal minimumReservation = commandeService.montantMinimumReservation(idCommande);

        // ⚠️ règle demandée: si acompte non atteint => on annule
        // (ça annule même si c'est le tout premier paiement)
        if (montantPaye.compareTo(minimumReservation) < 0) {

            // Annule commande + libère billets + supprime details_commande + montant_total = 0 etc.
            commandeService.annulerCommande(idCommande);

            // Optionnel: supprimer le paiement qu'on vient d'enregistrer (car commande annulée)
            // Si tu préfères garder la trace de tentative, commente la ligne suivante.
            // paiementRepository.deleteById(p.getId());

            throw new IllegalStateException(
                    "Acompte insuffisant (payé: " + montantPaye + ", minimum: " + minimumReservation + "). " +
                    "La commande a été annulée."
            );
        }

        // 3) statut paiement (partiel/complet) dans statut_paiement
        appliquerStatutPaiement(p);

        // 4) si paiement complet -> billets "paye"
        if (commandeService.paiementComplet(idCommande)) {
            marquerBilletsPayes(idCommande);

            // optionnel: statut commande
            cmd.setStatut("payee");
            commandeRepository.save(cmd);
        } else {
            // optionnel: statut commande
            if (cmd.getStatut() == null || cmd.getStatut().isBlank()) {
                cmd.setStatut("en_cours");
                commandeRepository.save(cmd);
            }
        }

        return p;
    }

    private void appliquerStatutPaiement(Paiement paiement) {

        Integer idCommande = paiement.getCommande().getId();
        boolean complet = commandeService.paiementComplet(idCommande);

        String libelle = complet ? "complet" : "partiel";

        PaiementStatut ref = paiementStatutRepository.findFirstByLibelleIgnoreCase(libelle)
                .orElseThrow(() -> new IllegalStateException("Référentiel paiement_statut manquant: " + libelle));

        StatutPaiement hist = new StatutPaiement();
        hist.setPaiement(paiement);
        hist.setPaiementStatut(ref);
        hist.setDateStatut(LocalDateTime.now());
        statutPaiementRepository.save(hist);
    }

    private void marquerBilletsPayes(Integer idCommande) {
        List<DetailsCommande> lignes = detailsCommandeRepository.findAllByCommande_Id(idCommande);

        for (DetailsCommande dc : lignes) {
            Billet b = dc.getBillet();
            if (b == null) continue;

            b.setStatut("paye");
            billetRepository.save(b);
        }
    }
}