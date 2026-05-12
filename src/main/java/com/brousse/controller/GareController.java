package com.brousse.controller;

import com.brousse.model.Gare;
import com.brousse.service.GareService;
import com.brousse.service.VilleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/gares")
public class GareController {

    @Autowired
    private GareService gareService;

    @Autowired
    private VilleService villeService;

    // =========================
    // LIST
    // =========================
    @GetMapping
    public String liste(
            @RequestParam(value = "actives", required = false) Boolean actives,
            Model model
    ) {
        model.addAttribute("gares", gareService.lister(actives));
        model.addAttribute("actives", Boolean.TRUE.equals(actives));
        return "gare/index";
    }

    // =========================
    // CREATE FORM
    // =========================
    @GetMapping("/form")
    public String formCreation(Model model) {
        model.addAttribute("mode", "create");
        model.addAttribute("gare", new Gare());
        model.addAttribute("villes", villeService.listerVilles());
        return "gare/form";
    }

    // =========================
    // CREATE POST
    // =========================
    @PostMapping
    public String create(
            @RequestParam("nom") String nom,
            @RequestParam("idVille") Integer idVille,
            @RequestParam(value = "adresse", required = false) String adresse,
            Model model
    ) {
        try {
            gareService.creer(nom, idVille, adresse);
            return "redirect:/gares";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("mode", "create");
            model.addAttribute("villes", villeService.listerVilles());

            Gare g = new Gare();
            g.setNom(nom);
            g.setAdresse(adresse);
            model.addAttribute("gare", g);
            model.addAttribute("idVilleSelected", idVille);

            return "gare/form";
        }
    }

    // =========================
    // EDIT FORM
    // =========================
    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") Integer id, Model model) {
        Gare g = gareService.trouverParId(id);

        model.addAttribute("mode", "edit");
        model.addAttribute("gare", g);
        model.addAttribute("villes", villeService.listerVilles());
        model.addAttribute("idVilleSelected", g.getVille() != null ? g.getVille().getId() : null);

        return "gare/form";
    }

    // =========================
    // UPDATE POST
    // =========================
    @PostMapping("/{id}")
    public String update(
            @PathVariable("id") Integer id,
            @RequestParam("nom") String nom,
            @RequestParam("idVille") Integer idVille,
            @RequestParam(value = "adresse", required = false) String adresse,
            @RequestParam(value = "active", required = false) Boolean active,
            Model model
    ) {
        try {
            gareService.modifier(id, nom, idVille, adresse, active);
            return "redirect:/gares";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("mode", "edit");
            model.addAttribute("villes", villeService.listerVilles());

            Gare g = gareService.trouverParId(id);
            g.setNom(nom);
            g.setAdresse(adresse);
            if (active != null) g.setActive(active);

            model.addAttribute("gare", g);
            model.addAttribute("idVilleSelected", idVille);

            return "gare/form";
        }
    }

    // =========================
    // ACTIVER / DESACTIVER
    // =========================
    @PostMapping("/{id}/desactiver")
    public String desactiver(@PathVariable("id") Integer id) {
        gareService.setActive(id, false);
        return "redirect:/gares";
    }

    @PostMapping("/{id}/activer")
    public String activer(@PathVariable("id") Integer id) {
        gareService.setActive(id, true);
        return "redirect:/gares";
    }
}