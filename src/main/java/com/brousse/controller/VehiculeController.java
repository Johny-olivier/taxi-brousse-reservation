package com.brousse.controller;

import com.brousse.model.Vehicule;
import com.brousse.repository.VehiculeModeleRepository;
// import com.brousse.repository.CategorieRepository; // <-- supprimé car plus utilisé
import com.brousse.service.VehiculeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/vehicules")
public class VehiculeController {

    @Autowired
    private VehiculeService vehiculeService;

    // @Autowired
    // private CategorieRepository categorieRepository; // <-- supprimé

    @Autowired
    private VehiculeModeleRepository vehiculeModeleRepository;

    // =========================
    // LIST
    // =========================
    @GetMapping
    public String list(Model model) {
        model.addAttribute("vehicules", vehiculeService.lister());
        return "vehicules/list";
    }

    // =========================
    // DETAIL
    // =========================
    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        try {
            Vehicule vehicule = vehiculeService.trouverParId(id);

            model.addAttribute("vehicule", vehicule);

            // Optionnel: afficher places + historiques
            model.addAttribute("places", vehiculeService.placesVehicule(id));
            model.addAttribute("statuts", vehiculeService.historiqueStatuts(id));
            model.addAttribute("maintenances", vehiculeService.historiqueMaintenances(id));

            return "vehicules/detail";
        } catch (Exception e) {
            return "redirect:/vehicules";
        }
    }

    // =========================
    // CREATE FORM
    // =========================
    @GetMapping("/create")
    public String showCreateForm(Model model) {
        // model.addAttribute("categories", categorieRepository.findAll()); // <-- supprimé
        model.addAttribute("modeles", vehiculeModeleRepository.findAll());
        return "vehicules/create";
    }

    // =========================
    // CREATE POST
    // =========================
    @PostMapping
    public String create(
            @RequestParam String immatriculation,
            @RequestParam(required = false) BigDecimal consommationL100km,
            // @RequestParam Integer idCategorie, // <-- supprimé
            @RequestParam Integer idVehiculeModele,
            Model model
    ) {
        try {
            // Vehicule v = vehiculeService.creerVehicule(immatriculation, consommationL100km, idCategorie, idVehiculeModele);
            Vehicule v = vehiculeService.creerVehicule(immatriculation, consommationL100km, idVehiculeModele);
            return "redirect:/vehicules/" + v.getId();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());

            model.addAttribute("modeles", vehiculeModeleRepository.findAll());
            // model.addAttribute("categories", categorieRepository.findAll()); // <-- supprimé

            model.addAttribute("immatriculation", immatriculation);
            model.addAttribute("consommationL100km", consommationL100km);
            // model.addAttribute("idCategorieSelected", idCategorie); // <-- supprimé
            model.addAttribute("idVehiculeModeleSelected", idVehiculeModele);

            return "vehicules/create";
        }
    }

    // =========================
    // EDIT FORM
    // =========================
    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Integer id, Model model) {
        try {
            Vehicule v = vehiculeService.trouverParId(id);

            model.addAttribute("vehiculeId", id);
            model.addAttribute("immatriculation", v.getImmatriculation());
            model.addAttribute("consommationL100km", v.getConsommationL100km());

            model.addAttribute("modeles", vehiculeModeleRepository.findAll());
            // model.addAttribute("categories", categorieRepository.findAll()); // <-- supprimé

            // model.addAttribute("idCategorieSelected", v.getCategorie() != null ? v.getCategorie().getId() : null); // <-- supprimé
            model.addAttribute("idVehiculeModeleSelected", v.getVehiculeModele() != null ? v.getVehiculeModele().getId() : null);

            return "vehicules/edit";
        } catch (Exception e) {
            return "redirect:/vehicules";
        }
    }

    // =========================
    // UPDATE POST
    // =========================
    @PostMapping("/{id}")
    public String update(
            @PathVariable Integer id,
            @RequestParam(required = false) String immatriculation,
            @RequestParam(required = false) BigDecimal consommationL100km,
            // @RequestParam(required = false) Integer idCategorie, // <-- supprimé
            @RequestParam(required = false) Integer idVehiculeModele,
            Model model
    ) {
        try {
            // vehiculeService.modifierVehicule(id, immatriculation, consommationL100km, idCategorie, idVehiculeModele);
            vehiculeService.modifierVehicule(id, immatriculation, consommationL100km, idVehiculeModele);
            return "redirect:/vehicules/" + id;
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());

            model.addAttribute("vehiculeId", id);
            model.addAttribute("immatriculation", immatriculation);
            model.addAttribute("consommationL100km", consommationL100km);

            model.addAttribute("modeles", vehiculeModeleRepository.findAll());
            // model.addAttribute("categories", categorieRepository.findAll()); // <-- supprimé

            // model.addAttribute("idCategorieSelected", idCategorie); // <-- supprimé
            model.addAttribute("idVehiculeModeleSelected", idVehiculeModele);

            return "vehicules/edit";
        }
    }

    // =========================
    // ACTIONS STATUT
    // =========================
    @PostMapping("/{id}/maintenance")
    public String maintenance(
            @PathVariable Integer id,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) BigDecimal cout,
            @RequestParam(required = false) LocalDateTime date
    ) {
        vehiculeService.mettreEnMaintenance(id, description, cout, date);
        return "redirect:/vehicules/" + id;
    }

    @PostMapping("/{id}/terminer-maintenance")
    public String terminerMaintenance(
            @PathVariable Integer id,
            @RequestParam("idMaintenance") Integer idMaintenance,
            @RequestParam("dateFin") LocalDateTime dateFin
    ) {
        vehiculeService.terminerMaintenance(id, idMaintenance, dateFin);
        return "redirect:/vehicules/" + id;
    }

    @PostMapping("/{id}/activer")
    public String activer(@PathVariable Integer id) {
        vehiculeService.activer(id);
        return "redirect:/vehicules/" + id;
    }

    @PostMapping("/{id}/panne")
    public String panne(@PathVariable Integer id) {
        vehiculeService.mettreEnPanne(id);
        return "redirect:/vehicules/" + id;
    }

    // =========================
    // HISTORIQUES
    // =========================
    @GetMapping("/{id}/historique-statuts")
    public String historiqueStatuts(@PathVariable Integer id, Model model) {
        model.addAttribute("statuts", vehiculeService.historiqueStatuts(id));
        model.addAttribute("vehiculeId", id);
        return "vehicules/historique-statuts";
    }

    @GetMapping("/{id}/historique-maintenance")
    public String historiqueMaintenance(@PathVariable Integer id, Model model) {
        model.addAttribute("maintenances", vehiculeService.historiqueMaintenances(id));
        model.addAttribute("vehiculeId", id);
        return "vehicules/historique-maintenance";
    }
}
