package com.brousse.controller;

import com.brousse.model.*;
import com.brousse.repository.*;
import com.brousse.service.BilletService;
import com.brousse.service.PlaceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/billets")
public class BilletController {

    @Autowired private BilletService billetService;
    @Autowired private PlaceService placeService;

    @Autowired private VoyageRepository voyageRepository;
    @Autowired private PlaceRepository placeRepository;
    @Autowired private ClientRepository clientRepository;
    @Autowired private CommandeRepository commandeRepository;
    @Autowired private DetailsCommandeRepository detailsCommandeRepository;
    @Autowired private BilletRepository billetRepository;

    // =========================
    // 1) Voir les places d’un voyage + dispo
    // =========================
    @GetMapping("/voyage/{idVoyage}/places")
    public String voirPlacesVoyage(@PathVariable Integer idVoyage, Model model) {

        Voyage voyage = voyageRepository.findById(idVoyage)
                .orElseThrow(() -> new IllegalArgumentException("Voyage introuvable"));

        Integer idVehicule = voyage.getVehicule().getId();
        List<Place> toutesLesPlaces = placeRepository.findByVehicule_IdOrderByNumeroAsc(idVehicule);

        List<Map<String, Object>> placesInfo = new ArrayList<>();

        for (Place place : toutesLesPlaces) {
            Map<String, Object> info = new HashMap<>();
            info.put("place", place);

            boolean dispo = placeService.isPlaceDisponible(place.getId(), idVoyage);
            info.put("disponible", dispo);

            if (!dispo) {
                // Optionnel : montrer le billet qui bloque la place
                Billet billet = billetRepository.findFirstByVoyage_IdAndPlace_Id(idVoyage, place.getId()).orElse(null);
                info.put("billet", billet);
                // si billet contient client/commande (selon ton modèle) tu peux l’afficher dans la vue
            }

            placesInfo.add(info);
        }

        model.addAttribute("voyage", voyage);
        model.addAttribute("placesInfo", placesInfo);

        return "billets/places-voyage"; 
    }

    // =========================
    // 2) Form : créer une commande + ajouter un billet
    // =========================
    @GetMapping("/voyage/{idVoyage}/place/{idPlace}/acheter")
    public String showAcheterForm(
            @PathVariable Integer idVoyage,
            @PathVariable Integer idPlace,
            Model model
    ) {
        // Vérifier la dispo
        if (!placeService.isPlaceDisponible(idPlace, idVoyage)) {
            return "redirect:/billets/voyage/" + idVoyage + "/places";
        }

        Voyage voyage = voyageRepository.findById(idVoyage).orElse(null);
        Place place = placeRepository.findById(idPlace).orElse(null);
        if (voyage == null || place == null) return "redirect:/voyages";

        model.addAttribute("voyage", voyage);
        model.addAttribute("place", place);
        model.addAttribute("clients", clientRepository.findAll());

        model.addAttribute("idCommande", null);

        return "billets/acheter-form";
    }

    // =========================
    // 3) POST : acheter (commande + details + billet)
    // =========================
    @PostMapping("/voyage/{idVoyage}/place/{idPlace}/acheter")
    public String acheterBillet(
            @PathVariable Integer idVoyage,
            @PathVariable Integer idPlace,
            @RequestParam Integer idClient,
            @RequestParam(required = false) Integer idCommande,
            Model model
    ) {
        try {
            // 1) si pas de commande → on en crée une
            Commande cmd;
            if (idCommande == null) {
                cmd = billetService.creerCommande(idClient, LocalDateTime.now());
            } else {
                cmd = commandeRepository.findById(idCommande)
                        .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));
                // optionnel : vérifier que la commande appartient bien au client
                if (cmd.getClient() == null || !cmd.getClient().getId().equals(idClient)) {
                    throw new IllegalArgumentException("Cette commande n'appartient pas à ce client.");
                }
            }

            // 2) ajouter billet à la commande
            Billet billet = billetService.ajouterBilletACommande(cmd.getId(), idVoyage, idPlace);

            // 3) redirection : détail billet (ou détail commande)
            return "redirect:/billets/" + billet.getId();

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("voyage", voyageRepository.findById(idVoyage).orElse(null));
            model.addAttribute("place", placeRepository.findById(idPlace).orElse(null));
            model.addAttribute("clients", clientRepository.findAll());
            model.addAttribute("idClient", idClient);
            model.addAttribute("idCommande", idCommande);
            return "billets/acheter-form";
        }
    }

    // =========================
    // 4) Détail billet
    // =========================
    @GetMapping("/{idBillet}")
    public String detailBillet(@PathVariable Integer idBillet, Model model) {

        Billet billet = billetRepository.findById(idBillet)
                .orElseThrow(() -> new IllegalArgumentException("Billet introuvable"));

        DetailsCommande dc = detailsCommandeRepository.findFirstByBillet_Id(idBillet).orElse(null);

        model.addAttribute("billet", billet);
        model.addAttribute("detailsCommande", dc);

        return "billets/detail";
    }
}