package com.brousse.service;

import com.brousse.model.*;
import com.brousse.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class CommandeService {

    @Autowired private CommandeRepository commandeRepository;
    @Autowired private DetailsCommandeRepository detailsCommandeRepository;
    @Autowired private RegleGestionRepository regleGestionRepository;
    @Autowired private PaiementRepository paiementRepository;
    @Autowired private BilletRepository billetRepository;

    private static final String REGLE_POURCENTAGE_RESERVATION = "pourcentage_reservation";
    private static final String REGLE_NB_JOUR_AVANT_DEPART = "nb_jour_avant_depart";

    @Transactional(readOnly = true)
    public Commande trouverCommande(Integer idCommande) {
        return commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));
    }

    @Transactional(readOnly = true)
    public BigDecimal totalPaye(Integer idCommande) {
        return paiementRepository.sumMontantByCommande(idCommande).orElse(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public int pourcentageReservation() {
        RegleGestion rg = regleGestionRepository.findFirstByLibelle(REGLE_POURCENTAGE_RESERVATION)
                .orElseThrow(() -> new IllegalStateException("Règle manquante: " + REGLE_POURCENTAGE_RESERVATION));
        return Integer.parseInt(rg.getValeur());
    }

    @Transactional(readOnly = true)
    public int nbJourAvantDepart() {
        RegleGestion rg = regleGestionRepository.findFirstByLibelle(REGLE_NB_JOUR_AVANT_DEPART)
                .orElseThrow(() -> new IllegalStateException("Règle manquante: " + REGLE_NB_JOUR_AVANT_DEPART));
        return Integer.parseInt(rg.getValeur());
    }

    /**
     * Date depart de la commande = plus proche dateDepart parmi les billets.
     * Retourne null si aucun billet.
     */
    @Transactional(readOnly = true)
    public LocalDateTime dateDepartCommande(Integer idCommande) {
        List<DetailsCommande> lignes = detailsCommandeRepository.findAllByCommande_Id(idCommande);
        return lignes.stream()
                .map(DetailsCommande::getBillet)
                .filter(b -> b != null && b.getVoyage() != null && b.getVoyage().getDateDepart() != null)
                .map(b -> b.getVoyage().getDateDepart())
                .min(Comparator.naturalOrder())
                .orElse(null);
    }

    /**
     * Montant minimum pour que la reservation soit valide (ex: 50%)
     */
    @Transactional(readOnly = true)
    public BigDecimal montantMinimumReservation(Integer idCommande) {
        Commande cmd = trouverCommande(idCommande);
        BigDecimal total = cmd.getMontantTotal() == null ? BigDecimal.ZERO : cmd.getMontantTotal();

        BigDecimal pct = new BigDecimal(pourcentageReservation());
        return total.multiply(pct).divide(new BigDecimal("100"));
    }

    @Transactional(readOnly = true)
    public boolean reservationValide(Integer idCommande) {
        BigDecimal paye = totalPaye(idCommande);
        BigDecimal min = montantMinimumReservation(idCommande);
        return paye.compareTo(min) >= 0;
    }

    @Transactional(readOnly = true)
    public boolean paiementComplet(Integer idCommande) {
        Commande cmd = trouverCommande(idCommande);
        BigDecimal total = cmd.getMontantTotal() == null ? BigDecimal.ZERO : cmd.getMontantTotal();
        BigDecimal paye = totalPaye(idCommande);
        return paye.compareTo(total) >= 0;
    }

    @Transactional
    public void annulerCommande(Integer idCommande) {

        Commande cmd = commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));

        // 1) récupérer tous les billets liés
        List<DetailsCommande> lignes = detailsCommandeRepository.findAllByCommande_Id(idCommande);

        for (DetailsCommande dc : lignes) {
            Billet billet = dc.getBillet();
            if (billet != null) {
                // libérer le billet
                billet.setStatut("disponible");
                billetRepository.save(billet);
            }
        }

        // 2) supprimer les liens commande <-> billets
        detailsCommandeRepository.deleteAll(lignes);

        // 3) remettre le montant à zéro
        cmd.setMontantTotal(BigDecimal.ZERO);

        // 4) statut commande
        cmd.setStatut("annulee");

        commandeRepository.save(cmd);
    }  
}