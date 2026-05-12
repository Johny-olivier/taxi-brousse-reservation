package com.brousse.controller;

import com.brousse.model.Bagage;
import com.brousse.model.Billet;
import com.brousse.repository.BilletRepository;
import com.brousse.service.BagageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/bagages")
public class BagageController {

    @Autowired private BagageService bagageService;
    @Autowired private BilletRepository billetRepository;

    // =========================
    // PAGE : bagages d'un billet
    // =========================
    @GetMapping("/billet/{idBillet}")
    public String pageBagageBillet(@PathVariable Integer idBillet, Model model) {

        Billet billet = billetRepository.findById(idBillet).orElse(null);
        if (billet == null) {
            return "redirect:/billets";
        }

        List<Bagage> bagages = bagageService.listerParBillet(idBillet);

        model.addAttribute("billet", billet);
        model.addAttribute("bagages", bagages);

        // valeurs par défaut pour form
        Bagage b = bagages.isEmpty() ? new Bagage() : bagages.get(0);
        model.addAttribute("nombreSacs", b.getNombreSacs());
        model.addAttribute("poidsTotal", b.getPoidsTotal());

        return "bagage/billet"; // templates/bagage/billet.html
    }

    // =========================
    // SUBMIT : upsert
    // =========================
    @PostMapping("/billet/{idBillet}")
    public String upsert(
            @PathVariable Integer idBillet,
            @RequestParam(required = false) Integer nombreSacs,
            @RequestParam BigDecimal poidsTotal,
            Model model
    ) {
        try {
            bagageService.upsertBagage(idBillet, nombreSacs, poidsTotal);
            return "redirect:/bagages/billet/" + idBillet;
        } catch (Exception e) {
            Billet billet = billetRepository.findById(idBillet).orElse(null);
            if (billet == null) return "redirect:/billets";

            List<Bagage> bagages = bagageService.listerParBillet(idBillet);

            model.addAttribute("billet", billet);
            model.addAttribute("bagages", bagages);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("nombreSacs", nombreSacs);
            model.addAttribute("poidsTotal", poidsTotal);

            return "bagage/billet";
        }
    }

    // =========================
    // DELETE
    // =========================
    @PostMapping("/{idBagage}/delete")
    public String delete(@PathVariable Integer idBagage) {

        Bagage bagage = bagageService.findById(idBagage).orElse(null);
        Integer idBillet = (bagage != null && bagage.getBillet() != null) ? bagage.getBillet().getId() : null;

        bagageService.supprimerBagage(idBagage);

        if (idBillet != null) {
            return "redirect:/bagages/billet/" + idBillet;
        }
        return "redirect:/billets";
    }

}