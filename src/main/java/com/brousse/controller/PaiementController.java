package com.brousse.controller;

import com.brousse.model.Commande;
import com.brousse.repository.CommandeRepository;
import com.brousse.repository.MethodePaiementRepository;
import com.brousse.repository.PaiementRepository;
import com.brousse.service.CommandeService;
import com.brousse.service.PaiementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/paiements")
public class PaiementController {

    @Autowired private PaiementService paiementService;
    @Autowired private CommandeService commandeService;

    @Autowired private CommandeRepository commandeRepository;
    @Autowired private PaiementRepository paiementRepository;
    @Autowired private MethodePaiementRepository methodePaiementRepository;

    // =========================
    // PAGE PAIEMENT COMMANDE
    // =========================
    @GetMapping("/commande/{idCommande}")
    public String pagePaiement(@PathVariable Integer idCommande, Model model) {

        Commande cmd = commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));

        model.addAttribute("commande", cmd);
        model.addAttribute("paiements", paiementRepository.findByCommande_IdOrderByDatePaiementDesc(idCommande));
        model.addAttribute("methodes", methodePaiementRepository.findAll());

        model.addAttribute("totalPaye", commandeService.totalPaye(idCommande));
        model.addAttribute("minReservation", commandeService.montantMinimumReservation(idCommande));
        model.addAttribute("reservationValide", commandeService.reservationValide(idCommande));
        model.addAttribute("paiementComplet", commandeService.paiementComplet(idCommande));
        model.addAttribute("dateDepart", commandeService.dateDepartCommande(idCommande));
        model.addAttribute("nbJoursAvantDepart", commandeService.nbJourAvantDepart());

        return "paiements/commande";
    }

    // =========================
    // POST PAYER UNE COMMANDE
    // =========================
    @PostMapping("/commande/{idCommande}")
    public String payer(
            @PathVariable Integer idCommande,
            @RequestParam("montant") BigDecimal montant,
            @RequestParam("idMethodePaiement") Integer idMethodePaiement,
            RedirectAttributes ra
    ) {
        try {
            paiementService.payerCommande(idCommande, montant, idMethodePaiement);
            ra.addFlashAttribute("success", "Paiement enregistré.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/paiements/commande/" + idCommande;
    }

    // =========================
    // ANNULER MANUELLEMENT
    // =========================
    @PostMapping("/commande/{idCommande}/annuler")
    public String annulerCommande(
            @PathVariable Integer idCommande,
            RedirectAttributes ra
    ) {
        try {
            commandeService.annulerCommande(idCommande);
            ra.addFlashAttribute("success", "Commande annulée et billets libérés.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/paiements/commande/" + idCommande;
    }
}