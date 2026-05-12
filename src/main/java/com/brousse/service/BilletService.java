package com.brousse.service;

import com.brousse.model.*;
import com.brousse.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Transactional
public class BilletService {

    @Autowired private BilletRepository billetRepository;
    @Autowired private PlaceRepository placeRepository;
    @Autowired private VoyageRepository voyageRepository;
    @Autowired private TarifRepository tarifRepository;

    @Autowired private ClientRepository clientRepository;
    @Autowired private CommandeRepository commandeRepository;
    @Autowired private DetailsCommandeRepository detailsCommandeRepository;

    @Autowired private BagageRepository bagageRepository;
    @Autowired private RegleGestionRepository regleGestionRepository;

    @Autowired private PlaceService placeService;

    private static final String REGLE_BAGAGE_NORMAL = "bagage_normal_personne";

    // =========================
    // COMMANDE
    // =========================
    public Commande creerCommande(Integer idClient, LocalDateTime date) {
        Client client = clientRepository.findById(idClient)
                .orElseThrow(() -> new IllegalArgumentException("Client introuvable."));

        Commande cmd = new Commande();
        cmd.setClient(client);

        cmd.setDate(date != null ? date : LocalDateTime.now());

        cmd.setMontantTotal(BigDecimal.ZERO);

        return commandeRepository.save(cmd);
    }

    // =========================
    // AJOUT BILLET A COMMANDE
    // =========================
    public Billet ajouterBilletACommande(Integer idCommande, Integer idVoyage, Integer idPlace) {

        Commande cmd = commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));

        Voyage voyage = voyageRepository.findById(idVoyage)
                .orElseThrow(() -> new IllegalArgumentException("Voyage introuvable."));

        Place place = placeRepository.findById(idPlace)
                .orElseThrow(() -> new IllegalArgumentException("Place introuvable."));

        // 1) Place doit appartenir au véhicule du voyage
        Integer vehiculeVoyageId = voyage.getVehicule().getId();
        if (place.getVehicule() == null || !vehiculeVoyageId.equals(place.getVehicule().getId())) {
            throw new IllegalArgumentException("Cette place n'appartient pas au véhicule de ce voyage.");
        }

        // 2) Place dispo ?
        if (!placeService.isPlaceDisponible(idPlace, idVoyage)) {
            throw new IllegalStateException("Cette place est déjà réservée/achetée pour ce voyage.");
        }

        // 3) Tarif de base + surplus bagage (au moment de la réservation, bagage souvent = 0)
        BigDecimal montantTotal = calculerMontantBilletAvecSurplus(voyage, null);

        // 4) Créer billet
        Billet billet = new Billet();
        billet.setVoyage(voyage);
        billet.setPlace(place);
        billet.setMontantTotal(montantTotal);
        billet.setStatut("reserve");
        billet.setCodeBillet(genererCodeBillet());

        billet = billetRepository.save(billet);

        // 5) details_commande (liaison cmd <-> billet)
        DetailsCommande dc = new DetailsCommande();
        dc.setCommande(cmd);
        dc.setBillet(billet);
        detailsCommandeRepository.save(dc);

        // 6) recalc montant cmd (prend en compte billet.montant_total)
        recalculerMontantCommande(cmd.getId());

        return billet;
    }

    // =========================
    // RETRAIT
    // =========================
    public void retirerBilletDeCommande(Integer idCommande, Integer idBillet) {

        Commande cmd = commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));

        Billet billet = billetRepository.findById(idBillet)
                .orElseThrow(() -> new IllegalArgumentException("Billet introuvable."));

        detailsCommandeRepository.deleteByCommande_IdAndBillet_Id(idCommande, idBillet);

        // On rend le billet disponible
        billet.setStatut("disponible");
        billetRepository.save(billet);

        recalculerMontantCommande(cmd.getId());
    }

    // =========================
    // RECALC MONTANT COMMANDE
    // =========================
    public void recalculerMontantCommande(Integer idCommande) {

        Commande cmd = commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));

        detailsCommandeRepository.findAllByCommande_Id(idCommande).forEach(dc -> {
            Billet b = dc.getBillet();
            if (b != null && b.getVoyage() != null) {
                BigDecimal newMontant = calculerMontantBilletAvecSurplus(b.getVoyage(), b.getId());
                b.setMontantTotal(newMontant);
                billetRepository.save(b);
            }
        });

        // Somme finale
        BigDecimal total = detailsCommandeRepository.sumMontantBilletsByCommande(idCommande)
                .orElse(BigDecimal.ZERO);

        cmd.setMontantTotal(total);
        commandeRepository.save(cmd);
    }

    // =========================
    // CALCUL MONTANT BILLET
    // =========================

    /**
     * Calcul = tarif base + surplus bagage
     * - bagage_total: somme des bagages liés au billet (si billetId != null)
     * - quota_kg: regle_gestion bagage_normal_personne
     * - tarif_surplus: tarif.tarif_surplus_bagage (prix par kg)
     */
    private BigDecimal calculerMontantBilletAvecSurplus(Voyage voyage, Integer billetId) {

        Tarif tarif = trouverTarifApplicable(voyage);

        BigDecimal prixBase = nz(tarif.getTarif());
        BigDecimal tarifSurplusParKg = nz(tarif.getTarifSurplusBagage()); // ⚠️ getter à adapter si différent

        BigDecimal quotaKg = lireQuotaBagageKg();

        BigDecimal poidsTotalKg = BigDecimal.ZERO;
        if (billetId != null) {
            poidsTotalKg = nz(bagageRepository.sumPoidsTotalByBillet(billetId).orElse(BigDecimal.ZERO));
        }

        return calculerMontantTotalBillet(prixBase, tarifSurplusParKg, quotaKg, poidsTotalKg);
    }

    private Tarif trouverTarifApplicable(Voyage voyage) {

        Integer idTrajet = voyage.getTrajet().getId();

        // Integer idCategorie = voyage.getVehicule().getCategorie().getId(); // <-- supprimé car plus sur Vehicule
        Integer idCategorie = null; // <-- on récupère la catégorie via place et fonction PG si besoin

        LocalDate dateTarif = (voyage.getDateDepart() != null)
                ? voyage.getDateDepart().toLocalDate()
                : LocalDate.now();

        // ⚠️ à adapter si votre fonction PG fournit directement le tarif par place
        return tarifRepository
                .findTopByTrajet_IdAndCategorie_IdAndDateTarifLessThanEqualOrderByDateTarifDesc(
                        idTrajet, idCategorie, dateTarif
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Aucun tarif défini pour ce trajet et cette catégorie à la date " + dateTarif + "."
                ));
    }

    /**
     * Regle : bagage_normal_personne (en kg)
     */
    private BigDecimal lireQuotaBagageKg() {

        RegleGestion rg = regleGestionRepository.findFirstByLibelle(REGLE_BAGAGE_NORMAL)
                .orElseThrow(() -> new IllegalStateException(
                        "Règle de gestion manquante : " + REGLE_BAGAGE_NORMAL
                ));

        try {
            return new BigDecimal(rg.getValeur());
        } catch (Exception e) {
            throw new IllegalStateException("Valeur invalide pour la règle " + REGLE_BAGAGE_NORMAL + ": " + rg.getValeur());
        }
    }

    private BigDecimal calculerMontantTotalBillet(BigDecimal prixBase,
                                                  BigDecimal tarifSurplusParKg,
                                                  BigDecimal quotaKg,
                                                  BigDecimal poidsTotalKg) {

        prixBase = nz(prixBase);
        tarifSurplusParKg = nz(tarifSurplusParKg);
        quotaKg = nz(quotaKg);
        poidsTotalKg = nz(poidsTotalKg);

        BigDecimal surplus = poidsTotalKg.subtract(quotaKg);
        if (surplus.compareTo(BigDecimal.ZERO) <= 0 || tarifSurplusParKg.compareTo(BigDecimal.ZERO) <= 0) {
            return prixBase;
        }

        BigDecimal surplusArrondi = surplus.setScale(0, RoundingMode.CEILING);

        BigDecimal prixSurplus = surplusArrondi.multiply(tarifSurplusParKg);

        return prixBase.add(prixSurplus);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    // =========================
    // UTILS
    // =========================
    private String genererCodeBillet() {
        return "BIL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Transactional(readOnly = true)
    public BigDecimal calculerCA(Integer trajetId, LocalDateTime debut, LocalDateTime fin) {
        return billetRepository.sumCA(trajetId, debut, fin);
    }

}
