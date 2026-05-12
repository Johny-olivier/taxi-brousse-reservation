package com.brousse.service;

import com.brousse.model.Gare;
import com.brousse.model.Trajet;
import com.brousse.repository.GareRepository;
import com.brousse.repository.TrajetRepository;
import com.brousse.repository.VoyageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class TrajetService {

    @Autowired
    private TrajetRepository trajetRepository;

    @Autowired
    private GareRepository gareRepository;

    @Autowired
    private VoyageRepository voyageRepository;

    // ------------------- LISTE -------------------

    @Transactional(readOnly = true)
    public List<Trajet> lister(Boolean seulementActifs) {
        if (Boolean.TRUE.equals(seulementActifs)) {
            return trajetRepository.findByActiveTrueOrderByIdAsc();
        }
        return trajetRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public Trajet trouverParId(Integer id) {
        return trajetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Trajet introuvable."));
    }

    @Transactional(readOnly = true)
    public List<Gare> garesActives() {
        return gareRepository.findByActiveTrueOrderByNomAsc();
    }

    // ------------------- CRUD -------------------

    public Trajet creer(Integer idGareDepart,
                        Integer idGareArrivee,
                        BigDecimal distanceKm,
                        BigDecimal dureeEstimeeMinutes) {

        Gare depart = gareRepository.findById(idGareDepart)
                .orElseThrow(() -> new IllegalArgumentException("Gare de départ introuvable."));
        Gare arrivee = gareRepository.findById(idGareArrivee)
                .orElseThrow(() -> new IllegalArgumentException("Gare d'arrivée introuvable."));

        validerGares(depart, arrivee);
        validerDistanceDuree(distanceKm, dureeEstimeeMinutes);

        verifierDoublon(null, depart.getId(), arrivee.getId());

        Trajet t = new Trajet();
        t.setGareDepart(depart);
        t.setGareArrivee(arrivee);
        t.setDistanceKm(distanceKm);
        t.setDureeEstimeeMinutes(dureeEstimeeMinutes);
        t.setActive(true);

        return trajetRepository.save(t);
    }

    public Trajet modifier(Integer idTrajet,
                           Integer idGareDepart,
                           Integer idGareArrivee,
                           BigDecimal distanceKm,
                           BigDecimal dureeEstimeeMinutes) {

        Trajet t = trouverParId(idTrajet);

        Gare depart = gareRepository.findById(idGareDepart)
                .orElseThrow(() -> new IllegalArgumentException("Gare de départ introuvable."));
        Gare arrivee = gareRepository.findById(idGareArrivee)
                .orElseThrow(() -> new IllegalArgumentException("Gare d'arrivée introuvable."));

        validerGares(depart, arrivee);
        validerDistanceDuree(distanceKm, dureeEstimeeMinutes);
        verifierDoublon(idTrajet, depart.getId(), arrivee.getId());

        t.setGareDepart(depart);
        t.setGareArrivee(arrivee);
        t.setDistanceKm(distanceKm);
        t.setDureeEstimeeMinutes(dureeEstimeeMinutes);

        return trajetRepository.save(t);
    }

    // ------------------- ACTIVE / INACTIVE -------------------

    public Trajet setActive(Integer idTrajet, boolean active) {
        Trajet t = trouverParId(idTrajet);

        if (!active && Boolean.TRUE.equals(t.getActive())) {
            verifierPeutDesactiver(idTrajet);
        }

        t.setActive(active);
        return trajetRepository.save(t);
    }

    private void verifierPeutDesactiver(Integer idTrajet) {
        List<String> terminaux = List.of("termine", "annule");

        boolean existeNonTerminal = voyageRepository.existsVoyageNonTerminalPourTrajet(idTrajet, terminaux);

        if (existeNonTerminal) {
            throw new IllegalStateException(
                    "Impossible de désactiver : ce trajet est utilisé par des voyages non terminaux."
            );
        }
    }

    // ------------------- REGLES -------------------

    private void validerGares(Gare depart, Gare arrivee) {
        if (depart.getId().equals(arrivee.getId())) {
            throw new IllegalArgumentException("La gare de départ et la gare d'arrivée doivent être différentes.");
        }
        if (!Boolean.TRUE.equals(depart.getActive())) {
            throw new IllegalArgumentException("La gare de départ doit être active.");
        }
        if (!Boolean.TRUE.equals(arrivee.getActive())) {
            throw new IllegalArgumentException("La gare d'arrivée doit être active.");
        }
    }

    private void validerDistanceDuree(BigDecimal distanceKm, BigDecimal duree) {
        if (distanceKm == null || distanceKm.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La distance doit être > 0.");
        }
        if (duree == null || duree.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La durée estimée (minutes) doit être > 0.");
        }
    }

    private void verifierDoublon(Integer idTrajetEnEdition, Integer idDepart, Integer idArrivee) {
        Trajet existant = trajetRepository.findFirstByGareDepart_IdAndGareArrivee_Id(idDepart, idArrivee);

        if (existant != null) {
            if (idTrajetEnEdition == null || !existant.getId().equals(idTrajetEnEdition)) {
                throw new IllegalArgumentException("Un trajet identique (même départ et arrivée) existe déjà.");
            }
        }
    }
}