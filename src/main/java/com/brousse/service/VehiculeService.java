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
public class VehiculeService {

    @Autowired
    private VehiculeRepository vehiculeRepository;

    // @Autowired
    // private CategorieRepository categorieRepository; // <-- supprimé car plus utilisé

    @Autowired
    private VehiculeModeleRepository vehiculeModeleRepository;

    @Autowired
    private VehiculeStatutRepository vehiculeStatutRepository;

    @Autowired
    private StatutVehiculeRepository statutVehiculeRepository;

    @Autowired
    private VehiculeMaintenanceRepository vehiculeMaintenanceRepository;

    @Autowired
    private PlaceRepository placeRepository;

    // =========================
    // CREATE
    // =========================
    public Vehicule creerVehicule(String immatriculation,
                                  BigDecimal consommationL100km,
                                  // Integer idCategorie, // <-- supprimé
                                  Integer idVehiculeModele) {

        immatriculation = clean(immatriculation);

        if (immatriculation == null) throw new IllegalArgumentException("Immatriculation obligatoire.");
        // if (idCategorie == null) throw new IllegalArgumentException("Catégorie obligatoire."); // <-- supprimé
        if (idVehiculeModele == null) throw new IllegalArgumentException("Modèle véhicule obligatoire.");

        if (vehiculeRepository.existsByImmatriculationIgnoreCase(immatriculation)) {
            throw new IllegalArgumentException("Cette immatriculation existe déjà.");
        }

        // Categorie categorie = categorieRepository.findById(idCategorie)
        //        .orElseThrow(() -> new IllegalArgumentException("Catégorie introuvable.")); // <-- supprimé

        VehiculeModele modele = vehiculeModeleRepository.findById(idVehiculeModele)
                .orElseThrow(() -> new IllegalArgumentException("Modèle introuvable."));

        Vehicule v = new Vehicule();
        v.setImmatriculation(immatriculation);
        v.setConsommationL100km(consommationL100km);
        // v.setCategorie(categorie); // <-- supprimé
        v.setVehiculeModele(modele);

        v = vehiculeRepository.save(v);

        appliquerStatut(v.getId(), "disponible");

        return v;
    }

    // =========================
    // READ
    // =========================
    @Transactional(readOnly = true)
    public List<Vehicule> lister() {
        return vehiculeRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<Vehicule> listerDisponibles() {
        return vehiculeRepository.findVehiculesDisponibles();
    }

    @Transactional(readOnly = true)
    public Vehicule trouverParId(Integer id) {
        return vehiculeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Véhicule introuvable."));
    }

    @Transactional(readOnly = true)
    public List<Place> placesVehicule(Integer idVehicule) {
        return placeRepository.findByVehicule_IdOrderByNumeroAsc(idVehicule);
    }

    // =========================
    // UPDATE
    // =========================
    public Vehicule modifierVehicule(Integer id,
                                     String immatriculation,
                                     BigDecimal consommationL100km,
                                     // Integer idCategorie, // <-- supprimé
                                     Integer idVehiculeModele) {

        Vehicule v = trouverParId(id);

        immatriculation = clean(immatriculation);

        if (immatriculation != null && !immatriculation.equalsIgnoreCase(v.getImmatriculation())) {
            if (vehiculeRepository.existsByImmatriculationIgnoreCase(immatriculation)) {
                throw new IllegalArgumentException("Cette immatriculation existe déjà.");
            }
            v.setImmatriculation(immatriculation);
        }

        if (consommationL100km != null) {
            if (consommationL100km.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("La consommation doit être > 0.");
            }
            v.setConsommationL100km(consommationL100km);
        }

        // if (idCategorie != null) {
        //     Categorie categorie = categorieRepository.findById(idCategorie)
        //             .orElseThrow(() -> new IllegalArgumentException("Catégorie introuvable."));
        //     v.setCategorie(categorie);
        // } // <-- supprimé

        if (idVehiculeModele != null) {
            VehiculeModele modele = vehiculeModeleRepository.findById(idVehiculeModele)
                    .orElseThrow(() -> new IllegalArgumentException("Modèle introuvable."));
            v.setVehiculeModele(modele);
        }

        return vehiculeRepository.save(v);
    }

    // =========================
    // STATUTS (historique)
    // =========================
    public void mettreEnMaintenance(Integer idVehicule, String description, BigDecimal cout, LocalDateTime date) {
        Vehicule v = trouverParId(idVehicule);

        VehiculeMaintenance m = new VehiculeMaintenance();
        m.setVehicule(v);
        m.setDateMaintenance(date);
        m.setDateFin(null);
        m.setDescription(clean(description));
        m.setCout(cout);

        vehiculeMaintenanceRepository.save(m);

        appliquerStatut(idVehicule, "en_maintenance");
    }

    public void terminerMaintenance(Integer idVehicule, Integer idMaintenance, LocalDateTime date) {
        Vehicule v = trouverParId(idVehicule);

        VehiculeMaintenance m = vehiculeMaintenanceRepository.findById(idMaintenance)
                .orElseThrow(() -> new IllegalArgumentException("Maintenance introuvable."));

        if (m.getVehicule() == null || !m.getVehicule().getId().equals(v.getId())) {
            throw new IllegalArgumentException("Cette maintenance n'appartient pas à ce véhicule.");
        }

        if (m.getDateFin() != null) {
            throw new IllegalStateException("Maintenance déjà terminée.");
        }

        m.setDateFin(date);
        vehiculeMaintenanceRepository.save(m);

        appliquerStatut(idVehicule, "disponible");
    }

    public void mettreEnPanne(Integer idVehicule) {
        trouverParId(idVehicule);
        appliquerStatut(idVehicule, "en_panne");
    }

    public void activer(Integer idVehicule) {
        trouverParId(idVehicule);
        appliquerStatut(idVehicule, "disponible");
    }

    // =========================
    // HISTORIQUES
    // =========================
    @Transactional(readOnly = true)
    public List<StatutVehicule> historiqueStatuts(Integer idVehicule) {
        return statutVehiculeRepository.findByVehicule_IdOrderByDateStatutDescIdDesc(idVehicule);
    }

    @Transactional(readOnly = true)
    public List<VehiculeMaintenance> historiqueMaintenances(Integer idVehicule) {
        return vehiculeMaintenanceRepository.findByVehicule_IdOrderByDateMaintenanceDesc(idVehicule);
    }

    // =========================
    // UTILS
    // =========================
    private void appliquerStatut(Integer idVehicule, String libelleStatut) {

        Vehicule v = trouverParId(idVehicule);

        VehiculeStatut ref = vehiculeStatutRepository.findByLibelleIgnoreCase(libelleStatut)
                .orElseThrow(() -> new IllegalArgumentException("Statut véhicule inconnu: " + libelleStatut));

        StatutVehicule last = statutVehiculeRepository.findFirstByVehicule_IdOrderByDateStatutDescIdDesc(idVehicule);
        if (last != null && last.getVehiculeStatut() != null
                && last.getVehiculeStatut().getId().equals(ref.getId())) {
            return;
        }

        StatutVehicule hist = new StatutVehicule();
        hist.setVehicule(v);
        hist.setVehiculeStatut(ref);
        hist.setDateStatut(LocalDateTime.now());

        statutVehiculeRepository.save(hist);
    }

    private String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }
}
