package com.brousse.service;

import com.brousse.model.*;
import com.brousse.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class BagageService {

    @Autowired private BagageRepository bagageRepository;
    @Autowired private BilletRepository billetRepository;
    @Autowired private DetailsCommandeRepository detailsCommandeRepository;

    @Autowired private BilletService billetService;

    // =========================
    // READ
    // =========================
    @Transactional(readOnly = true)
    public List<Bagage> listerParBillet(Integer idBillet) {
        return bagageRepository.findByBillet_IdOrderByIdAsc(idBillet);
    }

    @Transactional(readOnly = true)
    public Optional<Bagage> findById(Integer idBagage) {
        return bagageRepository.findById(idBagage);
    }

    // =========================
    // UPSERT (1 bagage / billet)
    // =========================

    /**
     * Crée ou met à jour le bagage d'un billet.
     * - 1 ligne bagage par billet (simple)
     * - Après modification : recalc billet + commande
     */
    public Bagage upsertBagage(Integer idBillet, Integer nombreSacs, BigDecimal poidsTotal) {

        if (idBillet == null) throw new IllegalArgumentException("Billet obligatoire.");
        if (poidsTotal == null || poidsTotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Poids total invalide.");
        }
        if (nombreSacs != null && nombreSacs < 0) {
            throw new IllegalArgumentException("Nombre de sacs invalide.");
        }

        Billet billet = billetRepository.findById(idBillet)
                .orElseThrow(() -> new IllegalArgumentException("Billet introuvable."));

        // on garde 1 bagage par billet : on cherche le premier
        Bagage bagage = bagageRepository.findFirstByBillet_Id(idBillet).orElse(null);

        if (bagage == null) {
            bagage = new Bagage();
            bagage.setBillet(billet);
        }

        bagage.setNombreSacs(nombreSacs);
        bagage.setPoidsTotal(poidsTotal);

        Bagage saved = bagageRepository.save(bagage);

        // Recalcul billet + commande
        Integer idCommande = detailsCommandeRepository.findFirstByBillet_Id(idBillet)
                .map(dc -> dc.getCommande().getId())
                .orElse(null);

        if (idCommande != null) {
            billetService.recalculerMontantCommande(idCommande);
        } else {
            // Si pas de commande : on peut quand même recalculer billet seul,
        }

        return saved;
    }

    // =========================
    // DELETE
    // =========================

    /**
     * Supprime le bagage du billet (remet surplus à 0).
     */
    public void supprimerBagage(Integer idBagage) {

        Bagage bagage = bagageRepository.findById(idBagage)
                .orElseThrow(() -> new IllegalArgumentException("Bagage introuvable."));

        Integer idBillet = (bagage.getBillet() != null) ? bagage.getBillet().getId() : null;

        bagageRepository.delete(bagage);

        if (idBillet != null) {
            Integer idCommande = detailsCommandeRepository.findFirstByBillet_Id(idBillet)
                    .map(dc -> dc.getCommande().getId())
                    .orElse(null);

            if (idCommande != null) {
                billetService.recalculerMontantCommande(idCommande);
            }
        }
    }
}