package com.brousse.service;

import com.brousse.model.Gare;
import com.brousse.model.Ville;
import com.brousse.repository.GareRepository;
import com.brousse.repository.VilleRepository;
import com.brousse.repository.VoyageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class GareService {

    @Autowired
    private GareRepository gareRepository;

    @Autowired
    private VilleRepository villeRepository;

    @Autowired
    private VoyageRepository voyageRepository;

    // -------------------- LISTE --------------------

    @Transactional(readOnly = true)
    public List<Gare> lister(Boolean seulementActives) {
        if (Boolean.TRUE.equals(seulementActives)) {
            return gareRepository.findByActiveTrueOrderByNomAsc();
        }
        return gareRepository.findAllByOrderByNomAsc();
    }

    @Transactional(readOnly = true)
    public Gare trouverParId(Integer id) {
        return gareRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Gare introuvable."));
    }

    // -------------------- CRUD --------------------

    public Gare creer(String nom, Integer idVille, String adresse) {
        nom = clean(nom);
        adresse = clean(adresse);

        if (nom == null) throw new IllegalArgumentException("Le nom est obligatoire.");
        if (idVille == null) throw new IllegalArgumentException("La ville est obligatoire.");

        Ville ville = villeRepository.findById(idVille)
                .orElseThrow(() -> new IllegalArgumentException("Ville introuvable."));

        if (gareRepository.existsByNomIgnoreCaseAndVille_Id(nom, idVille)) {
            throw new IllegalArgumentException("Cette gare existe déjà pour cette ville.");
        }

        Gare g = new Gare();
        g.setNom(nom);
        g.setVille(ville);
        g.setAdresse(adresse);
        g.setActive(true);

        return gareRepository.save(g);
    }

    public Gare modifier(Integer id, String nom, Integer idVille, String adresse, Boolean active) {
        Gare g = trouverParId(id);

        nom = clean(nom);
        adresse = clean(adresse);

        if (nom == null) throw new IllegalArgumentException("Le nom est obligatoire.");
        if (idVille == null) throw new IllegalArgumentException("La ville est obligatoire.");

        Ville ville = villeRepository.findById(idVille)
                .orElseThrow(() -> new IllegalArgumentException("Ville introuvable."));

        if (gareRepository.existsByNomIgnoreCaseAndVille_IdAndIdNot(nom, idVille, id)) {
            throw new IllegalArgumentException("Une autre gare a déjà ce nom dans cette ville.");
        }

        // Gestion activation/désactivation
        if (active != null) {
            if (!active && Boolean.TRUE.equals(g.getActive())) {
                verifierPeutDesactiver(id);
                g.setActive(false);
            } else if (active && Boolean.FALSE.equals(g.getActive())) {
                g.setActive(true);
            }
        }

        g.setNom(nom);
        g.setVille(ville);
        g.setAdresse(adresse);

        return gareRepository.save(g);
    }

    public Gare setActive(Integer id, boolean active) {
        Gare g = trouverParId(id);

        if (!active && Boolean.TRUE.equals(g.getActive())) {
            verifierPeutDesactiver(id);
        }

        g.setActive(active);
        return gareRepository.save(g);
    }

    // -------------------- REGLES --------------------

    private void verifierPeutDesactiver(Integer idGare) {
        List<String> terminaux = List.of("termine", "annule");

        boolean bloque = voyageRepository.existsVoyageNonTerminalPourGare(idGare, terminaux);

        if (bloque) {
            throw new IllegalStateException(
                    "Impossible de désactiver : cette gare est utilisée par des voyages non terminaux."
            );
        }
    }

    // -------------------- UTILS --------------------

    private String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }
}