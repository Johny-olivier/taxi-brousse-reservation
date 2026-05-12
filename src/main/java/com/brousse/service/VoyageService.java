package com.brousse.service;

import com.brousse.model.*;
import com.brousse.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class VoyageService {

    @Autowired private VoyageRepository voyageRepository;              
    @Autowired private ChauffeurRepository chauffeurRepository;
    @Autowired private VehiculeRepository vehiculeRepository;
    @Autowired private TrajetRepository trajetRepository;              

    @Autowired private VoyageStatutRepository voyageStatutRepository;  
    @Autowired private StatutVoyageRepository statutVoyageRepository;   

    @Autowired private StatutVehiculeRepository statutVehiculeRepository;  
    @Autowired private BilletRepository billetRepository;
    @Autowired private DetailsCommandeRepository detailsCommandeRepository;
    @Autowired private PaiementRepository paiementRepository;

    private static final Duration MARGE_TURNAROUND = Duration.ofMinutes(15);

    @Autowired 
private TarifRepository tarifRepository;

@Autowired 
private PlaceRepository placeRepository;

@Transactional(readOnly = true)
public BigDecimal calculerRevenuMaximumTheorique(Integer idVoyage) {
    Voyage voyage = trouverParId(idVoyage);
    Integer trajetId = voyage.getTrajet().getId();
    Integer vehiculeId = voyage.getVehicule().getId();
    
    // Récupérer toutes les places du véhicule avec leurs catégories
    List<Place> places = placeRepository.findAllByVehicule_IdOrderByNumero(vehiculeId);
    
    BigDecimal revenuMax = BigDecimal.ZERO;
    
    // Pour chaque place, récupérer le tarif correspondant à sa catégorie
    for (Place place : places) {
        if (place.getCategorie() != null) {
            Optional<Tarif> tarifOpt = tarifRepository.findTarifActuelByTrajetAndCategorie(
                trajetId, 
                place.getCategorie().getId()
            );
            
            if (tarifOpt.isPresent() && tarifOpt.get().getTarif() != null) {
                revenuMax = revenuMax.add(tarifOpt.get().getTarif());
            }
        }
    }
    
    return revenuMax;
}

@Transactional(readOnly = true)
public Map<String, Object> calculerStatistiquesRevenuTheorique(Integer idVoyage) {
    Map<String, Object> stats = new HashMap<>();
    
    BigDecimal revenuMaxTheorique = calculerRevenuMaximumTheorique(idVoyage);
    BigDecimal revenuActuel = calculerRevenuActuel(idVoyage);
    BigDecimal revenuReserve = calculerRevenuReserve(idVoyage);
    double tauxRemplissage = calculerTauxRemplissage(idVoyage);
    
    stats.put("revenuMaximumTheorique", revenuMaxTheorique);
    stats.put("revenuActuel", revenuActuel);
    stats.put("revenuReserve", revenuReserve);
    stats.put("potentielRestant", revenuMaxTheorique.subtract(revenuActuel));
    stats.put("tauxRemplissage", tauxRemplissage);
    
    // Calculer aussi le taux de revenu (revenu actuel / revenu max théorique)
    double tauxRevenu = 0;
    if (revenuMaxTheorique.compareTo(BigDecimal.ZERO) > 0) {
        tauxRevenu = revenuActuel.divide(revenuMaxTheorique, 4, RoundingMode.HALF_UP)
                                 .multiply(BigDecimal.valueOf(100))
                                 .doubleValue();
    }
    stats.put("tauxRevenu", tauxRevenu);
    
    return stats;
}

    // =========================
    // CREATE (planning)
    // =========================
    public Voyage creerVoyage(LocalDateTime dateDepart,
                              Integer idChauffeur,
                              Integer idVehicule,
                              Integer idTrajet,
                              Integer idVoyageStatut) {

        if (dateDepart == null) throw new IllegalArgumentException("La date de départ est obligatoire.");
        if (dateDepart.isBefore(LocalDateTime.now().minusMinutes(2)))
            throw new IllegalArgumentException("La date de départ ne peut pas être dans le passé.");

        if (idChauffeur == null) throw new IllegalArgumentException("Le chauffeur est obligatoire.");
        if (idVehicule == null) throw new IllegalArgumentException("Le véhicule est obligatoire.");
        if (idTrajet == null) throw new IllegalArgumentException("Le trajet (itinéraire) est obligatoire.");
        if (idVoyageStatut == null) throw new IllegalArgumentException("Le statut est obligatoire.");

        Chauffeur chauffeur = chauffeurRepository.findById(idChauffeur)
                .orElseThrow(() -> new IllegalArgumentException("Chauffeur introuvable."));

        Vehicule vehicule = vehiculeRepository.findById(idVehicule)
                .orElseThrow(() -> new IllegalArgumentException("Véhicule introuvable."));

        if (!vehiculeEstDisponible(vehicule.getId()))
            throw new IllegalArgumentException("Ce véhicule n'est pas disponible.");

        Trajet trajet = trajetRepository.findById(idTrajet)
                .orElseThrow(() -> new IllegalArgumentException("Trajet (itinéraire) introuvable."));
                
        if (!Boolean.TRUE.equals(trajet.getActive())) {
            throw new IllegalArgumentException("Impossible : ce trajet est inactif.");
        }

        verifierDisponibiliteVehiculeEtChauffeur(chauffeur, vehicule, trajet, dateDepart, null);

        Voyage v = new Voyage();
        v.setDateDepart(dateDepart);
        v.setChauffeur(chauffeur);
        v.setVehicule(vehicule);
        v.setTrajet(trajet);

        VoyageStatut statutCourant = voyageStatutRepository.findById(idVoyageStatut)
                .orElseThrow(() -> new IllegalArgumentException("Statut invalide."));
        v.setVoyageStatut(statutCourant);

        v = voyageRepository.save(v);

        enregistrerHistoriqueStatut(v, statutCourant, "Création du voyage");

        return v;
    }

    // =========================
    // READ
    // =========================
    @Transactional(readOnly = true)
    public List<Voyage> listerVoyages(Boolean actifs) {
        if (Boolean.TRUE.equals(actifs)) {
            return voyageRepository.findNonTermines(List.of("termine", "annule"));
        }
        return voyageRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Voyage trouverParId(Integer id) {
        return voyageRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Voyage introuvable."));
    }

    // =========================
    // UPDATE
    // =========================
    public Voyage modifierVoyage(Integer idVoyage,
                                 LocalDateTime nouvelleDateDepart,
                                 Integer idChauffeur,
                                 Integer idVehicule,
                                 Integer idTrajet,
                                 Integer idVoyageStatut) {

        Voyage v = voyageRepository.findById(idVoyage)
                .orElseThrow(() -> new IllegalArgumentException("Voyage introuvable."));

        if (estTerminal(v)) {
            throw new IllegalStateException("Ce voyage est terminé et ne peut plus être modifié.");
        }

        boolean dejaParti = v.getDateDepart() != null
                && v.getDateDepart().isBefore(LocalDateTime.now().minusMinutes(2));

        // si déjà parti : seulement statut
        if (dejaParti) {
            appliquerStatut(v, idVoyageStatut, "Changement de statut (voyage déjà parti)");
            return voyageRepository.save(v);
        }

        if (nouvelleDateDepart == null) throw new IllegalArgumentException("La date de départ est obligatoire.");
        if (nouvelleDateDepart.isBefore(LocalDateTime.now().minusMinutes(2)))
            throw new IllegalArgumentException("La date de départ ne peut pas être dans le passé.");

        if (idChauffeur == null) throw new IllegalArgumentException("Le chauffeur est obligatoire.");
        if (idVehicule == null) throw new IllegalArgumentException("Le véhicule est obligatoire.");
        if (idTrajet == null) throw new IllegalArgumentException("Le trajet (itinéraire) est obligatoire.");

        Chauffeur chauffeur = chauffeurRepository.findById(idChauffeur)
                .orElseThrow(() -> new IllegalArgumentException("Chauffeur introuvable."));

        Vehicule vehicule = vehiculeRepository.findById(idVehicule)
                .orElseThrow(() -> new IllegalArgumentException("Véhicule introuvable."));

        if (!vehiculeEstDisponible(vehicule.getId()))
            throw new IllegalArgumentException("Ce véhicule n'est pas disponible.");

        Trajet trajet = trajetRepository.findById(idTrajet)
                .orElseThrow(() -> new IllegalArgumentException("Trajet (itinéraire) introuvable."));

        verifierDisponibiliteVehiculeEtChauffeur(chauffeur, vehicule, trajet, nouvelleDateDepart, v.getId());

        v.setDateDepart(nouvelleDateDepart);
        v.setChauffeur(chauffeur);
        v.setVehicule(vehicule);
        v.setTrajet(trajet);

        if (idVoyageStatut != null) {
            appliquerStatut(v, idVoyageStatut, "Modification du voyage");
        }

        return voyageRepository.save(v);
    }

    // =========================
    // STATUTS VOYAGE
    // =========================
    private void appliquerStatut(Voyage voyage, Integer idVoyageStatut, String commentaire) {
        if (estTerminal(voyage)) {
            throw new IllegalStateException("Le voyage est terminé, statut non modifiable.");
        }
        if (idVoyageStatut == null) {
            throw new IllegalArgumentException("Le statut est obligatoire.");
        }

        VoyageStatut ref = voyageStatutRepository.findById(idVoyageStatut)
                .orElseThrow(() -> new IllegalArgumentException("Statut invalide."));

        if (voyage.getVoyageStatut() != null && voyage.getVoyageStatut().getId().equals(ref.getId())) {
            return;
        }

        voyage.setVoyageStatut(ref);
        voyageRepository.save(voyage);

        enregistrerHistoriqueStatut(voyage, ref, commentaire);
    }

    private void enregistrerHistoriqueStatut(Voyage voyage, VoyageStatut ref, String commentaire) {
        StatutVoyage hist = new StatutVoyage();
        hist.setVoyage(voyage);
        hist.setVoyageStatut(ref);
        hist.setDateStatut(LocalDateTime.now());
        statutVoyageRepository.save(hist);
    }

    private boolean estTerminal(Voyage v) {
        if (v == null || v.getVoyageStatut() == null || v.getVoyageStatut().getLibelle() == null) return false;
        String lib = v.getVoyageStatut().getLibelle();
        return "termine".equalsIgnoreCase(lib) || "annule".equalsIgnoreCase(lib);
    }

    private boolean estAnnule(Voyage v) {
        if (v == null || v.getVoyageStatut() == null || v.getVoyageStatut().getLibelle() == null) return false;
        return "annule".equalsIgnoreCase(v.getVoyageStatut().getLibelle());
    }

    // =========================
    // VEHICULE DISPONIBLE ?
    // =========================
    private boolean vehiculeEstDisponible(Integer vehiculeId) {
        StatutVehicule last = statutVehiculeRepository.findFirstByVehicule_IdOrderByDateStatutDescIdDesc(vehiculeId);
        if (last == null || last.getVehiculeStatut() == null) return true;

        String lib = last.getVehiculeStatut().getLibelle();
        return lib != null && lib.equalsIgnoreCase("disponible");
    }

    // =========================
    // FIN ESTIMEE
    // =========================
    private LocalDateTime finEstimee(LocalDateTime depart, Trajet trajet) {
        if (trajet == null || trajet.getDureeEstimeeMinutes() == null) {
            return depart;
        }
        return depart.plusMinutes(
                trajet.getDureeEstimeeMinutes().setScale(0, RoundingMode.HALF_UP).longValue()
        );
    }

    private LocalDateTime finEstimee(Voyage v) {
        return finEstimee(v.getDateDepart(), v.getTrajet());
    }

    // =========================
    // AVANT / APRES (vehicule, chauffeur)
    // =========================
    private Voyage dernierVoyageVehiculeAvant(Integer vehiculeId, LocalDateTime date, Integer excludeId) {
        return voyageRepository
                .findByVehicule_IdAndDateDepartLessThanOrderByDateDepartDesc(vehiculeId, date, Pageable.ofSize(1))
                .stream()
                .filter(x -> excludeId == null || !x.getId().equals(excludeId))
                .findFirst()
                .orElse(null);
    }

    private Voyage prochainVoyageVehiculeApres(Integer vehiculeId, LocalDateTime date, Integer excludeId) {
        return voyageRepository
                .findByVehicule_IdAndDateDepartGreaterThanOrderByDateDepartAsc(vehiculeId, date, Pageable.ofSize(1))
                .stream()
                .filter(x -> excludeId == null || !x.getId().equals(excludeId))
                .findFirst()
                .orElse(null);
    }

    private Voyage dernierVoyageChauffeurAvant(Integer chauffeurId, LocalDateTime date, Integer excludeId) {
        return voyageRepository
                .findByChauffeur_IdAndDateDepartLessThanOrderByDateDepartDesc(chauffeurId, date, Pageable.ofSize(1))
                .stream()
                .filter(x -> excludeId == null || !x.getId().equals(excludeId))
                .findFirst()
                .orElse(null);
    }

    private Voyage prochainVoyageChauffeurApres(Integer chauffeurId, LocalDateTime date, Integer excludeId) {
        return voyageRepository
                .findByChauffeur_IdAndDateDepartGreaterThanOrderByDateDepartAsc(chauffeurId, date, Pageable.ofSize(1))
                .stream()
                .filter(x -> excludeId == null || !x.getId().equals(excludeId))
                .findFirst()
                .orElse(null);
    }

    // =========================
    // CHAINAGE (gare depart/arrivee)
    // =========================
    private void verifierChaine(
            String qui,
            Voyage prev,
            LocalDateTime newStart,
            LocalDateTime newEnd,
            Integer newDepartGareId,
            Integer newArriveeGareId,
            Voyage next
    ) {
        // AVANT
        if (prev != null && !estAnnule(prev)) {
            LocalDateTime prevEnd = finEstimee(prev).plus(MARGE_TURNAROUND);
            Integer prevArriveeId = prev.getTrajet().getGareArrivee().getId();

            if (newStart.isBefore(prevEnd)) {
                throw new IllegalArgumentException(qui + " indisponible : chevauchement avec le voyage précédent.");
            }
            if (!newDepartGareId.equals(prevArriveeId)) {
                throw new IllegalArgumentException(
                        qui + " est à une autre gare à cette heure (doit partir de : "
                                + prev.getTrajet().getGareArrivee().getNom() + ")."
                );
            }
        }

        // APRES
        if (next != null && !estAnnule(next)) {
            LocalDateTime nextStart = next.getDateDepart();
            Integer nextDepartId = next.getTrajet().getGareDepart().getId();

            if (newEnd.plus(MARGE_TURNAROUND).isAfter(nextStart)) {
                throw new IllegalArgumentException(qui + " indisponible : ta modification casse le voyage suivant.");
            }
            if (!newArriveeGareId.equals(nextDepartId)) {
                throw new IllegalArgumentException(
                        qui + " ne sera pas à la bonne gare pour le voyage suivant (doit partir de : "
                                + next.getTrajet().getGareDepart().getNom() + ")."
                );
            }
        }
    }

    private void verifierDisponibiliteVehiculeEtChauffeur(
            Chauffeur chauffeur,
            Vehicule vehicule,
            Trajet trajet,
            LocalDateTime dateDepart,
            Integer excludeVoyageId
    ) {
        LocalDateTime dateArrivee = finEstimee(dateDepart, trajet);
        Integer departGareId = trajet.getGareDepart().getId();
        Integer arriveeGareId = trajet.getGareArrivee().getId();

        // Vehicule
        Voyage prevV = dernierVoyageVehiculeAvant(vehicule.getId(), dateDepart, excludeVoyageId);
        Voyage nextV = prochainVoyageVehiculeApres(vehicule.getId(), dateDepart, excludeVoyageId);
        verifierChaine("Véhicule", prevV, dateDepart, dateArrivee, departGareId, arriveeGareId, nextV);

        // Chauffeur
        Voyage prevC = dernierVoyageChauffeurAvant(chauffeur.getId(), dateDepart, excludeVoyageId);
        Voyage nextC = prochainVoyageChauffeurApres(chauffeur.getId(), dateDepart, excludeVoyageId);
        verifierChaine("Chauffeur", prevC, dateDepart, dateArrivee, departGareId, arriveeGareId, nextC);
    }

    @Transactional(readOnly = true)
    public List<Billet> listerBilletsVoyage(Integer idVoyage) {
        trouverParId(idVoyage); // juste pour valider existence
        return billetRepository.findBilletsVoyageOrderByNumero(idVoyage);
    }

   private String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase();
    }

    private boolean isDispo(String s) { return "disponible".equals(norm(s)); }
    private boolean isReserve(String s) { return "reserve".equals(norm(s)); }
    private boolean isPaye(String s) { return "paye".equals(norm(s)); }


    @Transactional(readOnly = true)
    public String statutBilletFinal(Billet b) {
        if (b == null) return "disponible";

        String sb = norm(b.getStatut());
        if (!sb.isBlank()) return sb;

        // Fallback si jamais pas rempli (optionnel)
        return detailsCommandeRepository.findTopByBillet_IdOrderByIdDesc(b.getId())
                .map(DetailsCommande::getCommande)
                .map(cmd -> {
                    String sc = norm(cmd.getStatut());
                    if (sc.contains("annul")) return "annulee";
                    if (sc.contains("pay")) return "payee";

                    if (cmd.getId() != null && cmd.getMontantTotal() != null) {
                        var somme = paiementRepository.sumMontantByCommande(cmd.getId());
                        if (somme != null && somme.orElseThrow().compareTo(cmd.getMontantTotal()) >= 0) return "payee";
                    }
                    return "reservee";
                })
                .orElse("reservee");
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Integer> resumePlacesVoyage(Integer idVoyage) {
        List<Billet> billets = listerBilletsVoyage(idVoyage);

        int total = billets.size();
        int dispo = 0, reserve = 0, paye = 0;

        for (Billet b : billets) {
            String s = norm(b.getStatut());
            if (isDispo(s)) dispo++;
            else if (isReserve(s)) reserve++;
            else if (isPaye(s)) paye++;
            // si jamais une valeur inconnue : on la compte comme reserve (ou dispo), à toi
            else reserve++;
        }

        java.util.Map<String, Integer> r = new java.util.HashMap<>();
        r.put("total", total);
        r.put("disponibles", dispo);
        r.put("reservees", reserve);
        r.put("payees", paye);
        return r;
    }

    @Transactional(readOnly = true)
    public List<Billet> billetsDisponibles(Integer idVoyage) {
        return listerBilletsVoyage(idVoyage).stream()
                .filter(b -> isDispo(b.getStatut()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Billet> billetsReserves(Integer idVoyage) {
        return listerBilletsVoyage(idVoyage).stream()
                .filter(b -> isReserve(b.getStatut()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Billet> billetsPayes(Integer idVoyage) {
        return listerBilletsVoyage(idVoyage).stream()
                .filter(b -> isPaye(b.getStatut()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Voyage> listerVoyagesFiltres(Integer trajetId, LocalDateTime debut, LocalDateTime fin) {

        boolean hasTrajet = (trajetId != null);
        boolean hasDebut = (debut != null);
        boolean hasFin = (fin != null);

        if (hasTrajet && hasDebut && hasFin) {
            return voyageRepository.findByTrajet_IdAndDateDepartBetweenOrderByDateDepartDesc(trajetId, debut, fin);
        }
        if (hasTrajet && hasDebut) {
            return voyageRepository.findByTrajet_IdAndDateDepartGreaterThanEqualOrderByDateDepartDesc(trajetId, debut);
        }
        if (hasTrajet && hasFin) {
            return voyageRepository.findByTrajet_IdAndDateDepartLessThanEqualOrderByDateDepartDesc(trajetId, fin);
        }
        if (hasDebut && hasFin) {
            return voyageRepository.findByDateDepartBetweenOrderByDateDepartDesc(debut, fin);
        }
        if (hasTrajet) {
            return voyageRepository.findByTrajet_IdOrderByDateDepartDesc(trajetId);
        }
        if (hasDebut) {
            return voyageRepository.findByDateDepartGreaterThanEqualOrderByDateDepartDesc(debut);
        }
        if (hasFin) {
            return voyageRepository.findByDateDepartLessThanEqualOrderByDateDepartDesc(fin);
        }
        return voyageRepository.findAllByOrderByDateDepartDesc();
    }

    @Transactional(readOnly = true)
    public BigDecimal calculerRevenuMaximum(Integer idVoyage) {
        List<Billet> billets = listerBilletsVoyage(idVoyage);
        return billets.stream()
            .map(Billet::getMontantTotal)
            .filter(montant -> montant != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional(readOnly = true)
    public BigDecimal calculerRevenuActuel(Integer idVoyage) {
        List<Billet> billets = listerBilletsVoyage(idVoyage);
        return billets.stream()
            .filter(b -> isPaye(b.getStatut()))
            .map(Billet::getMontantTotal)
            .filter(montant -> montant != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional(readOnly = true)
    public BigDecimal calculerRevenuReserve(Integer idVoyage) {
        List<Billet> billets = listerBilletsVoyage(idVoyage);
        return billets.stream()
            .filter(b -> isReserve(b.getStatut()))
            .map(Billet::getMontantTotal)
            .filter(montant -> montant != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional(readOnly = true)
    public double calculerTauxRemplissage(Integer idVoyage) {
        List<Billet> billets = listerBilletsVoyage(idVoyage);
        long total = billets.size();
        long payees = billets.stream()
            .filter(b -> isPaye(b.getStatut()))
            .count();
        return total > 0 ? (payees * 100.0 / total) : 0;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> calculerStatistiquesRevenu(Integer idVoyage) {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("revenuMaximum", calculerRevenuMaximum(idVoyage));
        stats.put("revenuActuel", calculerRevenuActuel(idVoyage));
        stats.put("revenuReserve", calculerRevenuReserve(idVoyage));
        stats.put("tauxRemplissage", calculerTauxRemplissage(idVoyage));
        
        return stats;
    }

}