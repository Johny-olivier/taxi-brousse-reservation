package com.brousse.controller;

import com.brousse.model.Billet;
import com.brousse.model.Vehicule;
import com.brousse.model.Voyage;
import com.brousse.repository.*;
import com.brousse.service.VoyageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/voyages")
public class VoyageController {

    @Autowired
    private VoyageService voyageService;

    @Autowired
    private ChauffeurRepository chauffeurRepository;

    @Autowired
    private VehiculeRepository vehiculeRepository;

    @Autowired
    private TrajetRepository trajetRepository;

    @Autowired
    private VoyageStatutRepository voyageStatutRepository;

    @Autowired
    private VoyageRepository voyageRepository;

    @Autowired
    private BilletRepository billetRepository;

    private void chargerListesForm(Model model, Voyage voyageEnEdition) {
        model.addAttribute("chauffeurs", chauffeurRepository.findAll());
        model.addAttribute("trajets", trajetRepository.findAll());
        model.addAttribute("statuts", voyageStatutRepository.findAll());

        List<Vehicule> vehicules = new ArrayList<>(vehiculeRepository.findVehiculesDisponibles());

        // inclure le véhicule courant même s'il n'est pas "disponible"
        if (voyageEnEdition != null && voyageEnEdition.getVehicule() != null) {
            Integer currentId = voyageEnEdition.getVehicule().getId();

            boolean dejaDansListe = vehicules.stream().anyMatch(v -> v.getId().equals(currentId));
            if (!dejaDansListe) {
                Vehicule current = vehiculeRepository.findById(currentId).orElse(null);
                if (current != null) {
                    vehicules.add(0, current);
                }
            }
        }

        model.addAttribute("vehicules", vehicules);
    }

    private LocalDateTime parseDatetimeLocalToLdt(String dateDepart) {
        if (dateDepart == null || dateDepart.isBlank()) return null;
        // format HTML datetime-local : yyyy-MM-ddTHH:mm
        return LocalDateTime.parse(dateDepart);
    }

    @GetMapping
    public String liste(
            @RequestParam(value = "trajetId", required = false) Integer trajetId,
            @RequestParam(value = "dateDebut", required = false) String dateDebut,
            @RequestParam(value = "dateFin", required = false) String dateFin,
            Model model
    ) {
        LocalDateTime ldtDebut = parseDatetimeLocalToLdt(dateDebut);
        LocalDateTime ldtFin = parseDatetimeLocalToLdt(dateFin);

        // voyages filtrés (avec version SAFE)
        List<Voyage> voyages;
        if (trajetId != null && ldtDebut != null && ldtFin != null) {
            voyages = voyageRepository.findByTrajet_IdAndDateDepartBetweenOrderByDateDepartDesc(trajetId, ldtDebut, ldtFin);
        } else if (trajetId != null) {
            voyages = voyageRepository.findByTrajet_IdOrderByDateDepartDesc(trajetId);
        } else if (ldtDebut != null && ldtFin != null) {
            voyages = voyageRepository.findByDateDepartBetweenOrderByDateDepartDesc(ldtDebut, ldtFin);
        } else {
            voyages = voyageRepository.findAllByOrderByDateDepartDesc();
        }

        // CA encaissé = billets payés
        BigDecimal ca;
        if (trajetId != null && ldtDebut != null && ldtFin != null) ca = billetRepository.sumCA_ByTrajetAndDates(trajetId, ldtDebut, ldtFin);
        else if (trajetId != null) ca = billetRepository.sumCA_ByTrajet(trajetId);
        else if (ldtDebut != null && ldtFin != null) ca = billetRepository.sumCA_ByDates(ldtDebut, ldtFin);
        else ca = billetRepository.sumCA_All();

        model.addAttribute("voyages", voyages);
        model.addAttribute("trajets", trajetRepository.findAll());

        model.addAttribute("trajetId", trajetId);
        model.addAttribute("dateDebutValue", ldtDebut);
        model.addAttribute("dateFinValue", ldtFin);

        model.addAttribute("ca", ca);
        model.addAttribute("nbVoyages", voyages.size());

        return "voyage/index";
    }
    // ----- CREATE FORM -----
    @GetMapping("/form")
    public String formCreation(Model model) {
        model.addAttribute("mode", "create");
        model.addAttribute("voyage", new Voyage());
        model.addAttribute("dejaParti", false);

        chargerListesForm(model, null);
        return "voyage/form";
    }

    // ----- CREATE POST -----
    @PostMapping
    public String create(
            @RequestParam("dateDepart") String dateDepart,
            @RequestParam("idChauffeur") Integer idChauffeur,
            @RequestParam("idVehicule") Integer idVehicule,
            @RequestParam("idTrajet") Integer idTrajet,
            @RequestParam("idVoyageStatut") Integer idVoyageStatut,
            Model model
    ) {
        try {
            LocalDateTime ldt = parseDatetimeLocalToLdt(dateDepart);
            voyageService.creerVoyage(ldt, idChauffeur, idVehicule, idTrajet, idVoyageStatut);
            return "redirect:/voyages";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("mode", "create");
            model.addAttribute("voyage", new Voyage());
            model.addAttribute("dejaParti", false);

            chargerListesForm(model, null);
            return "voyage/form";
        }
    }

    // ----- EDIT FORM -----
    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") Integer id, Model model) {
        Voyage voyage = voyageService.trouverParId(id);

        boolean dejaParti = false;
        if (voyage.getDateDepart() != null) {
            dejaParti = voyage.getDateDepart().isBefore(LocalDateTime.now().minusMinutes(2));
        }

        model.addAttribute("mode", "edit");
        model.addAttribute("voyage", voyage);
        model.addAttribute("dejaParti", dejaParti);

        chargerListesForm(model, voyage);

        return "voyage/form";
    }

    // ----- UPDATE POST -----
    @PostMapping("/{id}")
    public String update(
            @PathVariable("id") Integer id,
            @RequestParam(value = "dateDepart", required = false) String dateDepart,
            @RequestParam(value = "idChauffeur", required = false) Integer idChauffeur,
            @RequestParam(value = "idVehicule", required = false) Integer idVehicule,
            @RequestParam(value = "idTrajet", required = false) Integer idTrajet,
            @RequestParam("idVoyageStatut") Integer idVoyageStatut,
            Model model
    ) {
        try {
            LocalDateTime ldt = parseDatetimeLocalToLdt(dateDepart);
            voyageService.modifierVoyage(id, ldt, idChauffeur, idVehicule, idTrajet, idVoyageStatut);
            return "redirect:/voyages";
        } catch (Exception e) {
            Voyage voyage = voyageService.trouverParId(id);

            boolean dejaParti = false;
            if (voyage.getDateDepart() != null) {
                dejaParti = voyage.getDateDepart().isBefore(LocalDateTime.now().minusMinutes(2));
            }

            model.addAttribute("error", e.getMessage());
            model.addAttribute("mode", "edit");
            model.addAttribute("voyage", voyage);
            model.addAttribute("dejaParti", dejaParti);

            chargerListesForm(model, voyage);

            return "voyage/form";
        }
    }

    // @GetMapping("/{id}")
    // public String detailVoyage(@PathVariable Integer id, Model model) {
    //     Optional<Voyage> optionalVoyage = voyageRepository.findById(id);
    //     if (optionalVoyage.isEmpty()) {
    //         return "redirect:/voyages"; 
    //     }

    //     Voyage voyage = optionalVoyage.get();

    //     // Récupérer les billets liés au voyage
    //     List<Billet> billets = billetRepository.findAllByVoyage(voyage);

    //     // Utilisez List<String>
    //     List<String> categories = billets.stream()
    //         .filter(b -> b.getPlace() != null && b.getPlace().getCategorie() != null)
    //         .map(b -> b.getPlace().getCategorie().getNom())
    //         .distinct()
    //         .collect(Collectors.toList());


    //     model.addAttribute("voyage", voyage);
    //     model.addAttribute("billets", billets);
    //     model.addAttribute("categoriesVoyage", categories);

    //     return "voyage/detail";
    // }

    @GetMapping("/{id}")
public String detailVoyage(@PathVariable Integer id, Model model) {
    Optional<Voyage> optionalVoyage = voyageRepository.findById(id);
    if (optionalVoyage.isEmpty()) {
        return "redirect:/voyages"; 
    }

    Voyage voyage = optionalVoyage.get();

    // Récupérer les billets liés au voyage
    List<Billet> billets = billetRepository.findBilletByVoyage(voyage.getId());

    // Catégories
    List<String> categories = billets.stream()
        .filter(b -> b.getPlace() != null && b.getPlace().getCategorie() != null)
        .map(b -> b.getPlace().getCategorie().getNom())
        .distinct()
        .collect(Collectors.toList());

    // Statistiques de revenus théoriques
    Map<String, Object> statsRevenu = voyageService.calculerStatistiquesRevenuTheorique(id);

    // Résumé des places
    Map<String, Integer> resume = voyageService.resumePlacesVoyage(id);

    model.addAttribute("voyage", voyage);
    model.addAttribute("billets", billets);
    model.addAttribute("categoriesVoyage", categories);
    model.addAttribute("resume", resume);
    model.addAttribute("revenuMaximumTheorique", statsRevenu.get("revenuMaximumTheorique"));
    model.addAttribute("revenuActuel", statsRevenu.get("revenuActuel"));
    model.addAttribute("revenuReserve", statsRevenu.get("revenuReserve"));
    model.addAttribute("potentielRestant", statsRevenu.get("potentielRestant"));
    model.addAttribute("tauxRemplissage", String.format("%.1f", statsRevenu.get("tauxRemplissage")));
    model.addAttribute("tauxRevenu", String.format("%.1f", statsRevenu.get("tauxRevenu")));

    return "voyage/detail";
}

}
