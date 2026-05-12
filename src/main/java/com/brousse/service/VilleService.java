package com.brousse.service;

import com.brousse.model.Ville;
import com.brousse.repository.VilleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class VilleService {

    @Autowired
    private VilleRepository villeRepository;

    // =========================
    // LISTE
    // =========================
    @Transactional(readOnly = true)
    public List<Ville> listerVilles() {
        return villeRepository.findAllByOrderByLibelleAsc();
    }

    // =========================
    // READ
    // =========================
    @Transactional(readOnly = true)
    public Ville trouverParId(Integer id) {
        return villeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ville introuvable."));
    }

    // =========================
    // CREATE
    // =========================
    public Ville creer(String libelle) {
        libelle = clean(libelle);
        if (libelle == null) {
            throw new IllegalArgumentException("Le libellé de la ville est obligatoire.");
        }

        if (villeRepository.existsByLibelleIgnoreCase(libelle)) {
            throw new IllegalArgumentException("Cette ville existe déjà.");
        }

        Ville v = new Ville();
        v.setLibelle(libelle);
        return villeRepository.save(v);
    }

    // =========================
    // UPDATE
    // =========================
    public Ville modifier(Integer id, String libelle) {
        Ville v = trouverParId(id);

        libelle = clean(libelle);
        if (libelle == null) {
            throw new IllegalArgumentException("Le libellé de la ville est obligatoire.");
        }

        if (villeRepository.existsByLibelleIgnoreCaseAndIdNot(libelle, id)) {
            throw new IllegalArgumentException("Une autre ville porte déjà ce nom.");
        }

        v.setLibelle(libelle);
        return villeRepository.save(v);
    }

    // =========================
    // UTILS
    // =========================
    private String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }
}