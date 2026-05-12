package com.brousse.controller;

import com.brousse.model.Trajet;
import com.brousse.service.GareService;
import com.brousse.service.TrajetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/trajets")
public class TrajetController {

    @Autowired
    private TrajetService trajetService;

    @Autowired
    private GareService gareService;

    private void chargerListesForm(Model model) {
        model.addAttribute("gares", gareService.lister(true));
    }

    // =========================
    // LIST
    // =========================
    @GetMapping
    public String index(
            @RequestParam(name = "actifs", required = false) Boolean actifs,
            Model model
    ) {
        List<Trajet> trajets = trajetService.lister(Boolean.TRUE.equals(actifs));

        model.addAttribute("trajets", trajets);
        model.addAttribute("actifs", Boolean.TRUE.equals(actifs));

        return "trajet/index";
    }

    // =========================
    // CREATE FORM
    // =========================
    @GetMapping("/form")
    public String formCreate(Model model) {
        model.addAttribute("mode", "create");
        model.addAttribute("trajet", new Trajet());
        chargerListesForm(model);
        return "trajet/form";
    }

    // =========================
    // CREATE POST
    // =========================
    @PostMapping
    public String create(@RequestParam("idGareDepart") Integer idGareDepart,
                         @RequestParam("idGareArrivee") Integer idGareArrivee,
                         @RequestParam("distanceKm") BigDecimal distanceKm,
                         @RequestParam("dureeEstimeeMinutes") BigDecimal dureeEstimeeMinutes,
                         Model model) {
        try {
            trajetService.creer(idGareDepart, idGareArrivee, distanceKm, dureeEstimeeMinutes);
            return "redirect:/trajets";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("mode", "create");

            Trajet t = new Trajet();
            t.setDistanceKm(distanceKm);
            t.setDureeEstimeeMinutes(dureeEstimeeMinutes);
            model.addAttribute("trajet", t);

            model.addAttribute("idGareDepartSelected", idGareDepart);
            model.addAttribute("idGareArriveeSelected", idGareArrivee);

            chargerListesForm(model);
            return "trajet/form";
        }
    }

    // =========================
    // EDIT FORM
    // =========================
    @GetMapping("/{id}/edit")
    public String formEdit(@PathVariable("id") Integer id, Model model) {
        Trajet trajet = trajetService.trouverParId(id);

        model.addAttribute("mode", "edit");
        model.addAttribute("trajet", trajet);

        model.addAttribute("idGareDepartSelected",
                trajet.getGareDepart() != null ? trajet.getGareDepart().getId() : null);
        model.addAttribute("idGareArriveeSelected",
                trajet.getGareArrivee() != null ? trajet.getGareArrivee().getId() : null);

        chargerListesForm(model);
        return "trajet/form";
    }

    // =========================
    // UPDATE POST
    // =========================
    @PostMapping("/{id}")
    public String update(@PathVariable("id") Integer id,
                         @RequestParam("idGareDepart") Integer idGareDepart,
                         @RequestParam("idGareArrivee") Integer idGareArrivee,
                         @RequestParam("distanceKm") BigDecimal distanceKm,
                         @RequestParam("dureeEstimeeMinutes") BigDecimal dureeEstimeeMinutes,
                         @RequestParam(value = "active", required = false) String activeCheckbox,
                         Model model) {
        try {
            Boolean active = (activeCheckbox != null);
            trajetService.modifier(id, idGareDepart, idGareArrivee, distanceKm, dureeEstimeeMinutes);
            trajetService.setActive(id, active);

            return "redirect:/trajets";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("mode", "edit");

            Trajet t = trajetService.trouverParId(id);
            model.addAttribute("trajet", t);

            model.addAttribute("idGareDepartSelected", idGareDepart);
            model.addAttribute("idGareArriveeSelected", idGareArrivee);

            chargerListesForm(model);
            return "trajet/form";
        }
    }

    // =========================
    // DESACTIVER / ACTIVER
    // =========================
    @PostMapping("/{id}/desactiver")
    public String desactiver(@PathVariable("id") Integer id) {
        trajetService.setActive(id, false);
        return "redirect:/trajets";
    }

    @PostMapping("/{id}/activer")
    public String activer(@PathVariable("id") Integer id) {
        trajetService.setActive(id, true);
        return "redirect:/trajets";
    }
}