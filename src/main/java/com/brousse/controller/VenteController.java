package com.brousse.controller;

import com.brousse.model.*;
import com.brousse.repository.*;
import com.brousse.service.BilletService;
import com.brousse.service.PaiementService;
import com.brousse.service.VoyageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequestMapping("/vente")
public class VenteController {

    @Autowired private ClientRepository clientRepository;
    @Autowired private MethodePaiementRepository methodePaiementRepository;

    @Autowired private VoyageService voyageService;
    @Autowired private VoyageRepository voyageRepository;

    @Autowired private BilletRepository billetRepository;
    @Autowired private DetailsCommandeRepository detailsCommandeRepository;
    @Autowired private CommandeRepository commandeRepository;

    @Autowired private BilletService billetService;
    @Autowired private PaiementService paiementService;

    // =========================
    // ECRAN 1 : Client + création commande
    // =========================
    @GetMapping
    public String accueil(
            @RequestParam(value = "q", required = false) String q,
            Model model
    ) {
        List<Client> clients = List.of();
        if (q != null && !q.isBlank()) {
            // recherche simple par nom/prenom OU telephone
            List<Client> a = clientRepository.findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCaseOrderByNomAsc(q, q);
            List<Client> b = clientRepository.findByTelephoneContainingOrderByNomAsc(q);
            // fusion sans doublon
            LinkedHashMap<Integer, Client> map = new LinkedHashMap<>();
            for (Client c : a) map.put(c.getId(), c);
            for (Client c : b) map.put(c.getId(), c);
            clients = new ArrayList<>(map.values());
        }

        model.addAttribute("q", q);
        model.addAttribute("clients", clients);
        return "vente/accueil";
    }

    @PostMapping("/client")
    public String creerClientEtCommande(
            @RequestParam("nom") String nom,
            @RequestParam("prenom") String prenom,
            @RequestParam("telephone") String telephone,
            @RequestParam(value = "email", required = false) String email
    ) {
        if (nom == null || nom.isBlank()) throw new IllegalArgumentException("Nom obligatoire.");
        if (prenom == null || prenom.isBlank()) throw new IllegalArgumentException("Prénom obligatoire.");
        if (telephone == null || telephone.isBlank()) throw new IllegalArgumentException("Téléphone obligatoire.");

        Client c = new Client();
        c.setNom(nom.trim());
        c.setPrenom(prenom.trim());
        c.setTelephone(telephone.trim());
        c.setEmail(email != null && !email.isBlank() ? email.trim() : null);
        c = clientRepository.save(c);

        Commande cmd = billetService.creerCommande(c.getId(), LocalDateTime.now());

        return "redirect:/vente/commande/" + cmd.getId();
    }

    @PostMapping("/client/{idClient}/commande")
    public String creerCommandePourClient(@PathVariable Integer idClient) {
        Commande cmd = billetService.creerCommande(idClient, LocalDateTime.now());
        return "redirect:/vente/commande/" + cmd.getId();
    }

    // =========================
    // ECRAN 2 : Commande (panier) + ajout billets multi-voyages
    // =========================
    @GetMapping("/commande/{idCommande}")
    public String panier(
            @PathVariable Integer idCommande,
            @RequestParam(value = "idVoyage", required = false) Integer idVoyage,
            Model model
    ) {
        Commande cmd = commandeRepository.findById(idCommande)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable."));

        Client client = cmd.getClient();

        // voyages à choisir (tu peux filtrer plus tard)
        List<Voyage> voyages = voyageRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Voyage::getDateDepart))
                .toList();

        // voyage sélectionné pour afficher billets
        Voyage voyageSelected = null;
        List<Billet> billets = List.of();

        if (idVoyage != null) {
            voyageSelected = voyageService.trouverParId(idVoyage);

            // billets triés par numéro de place
            billets = billetRepository.findBilletsVoyageOrderByNumero(idVoyage);
        }

        // lignes panier
        List<DetailsCommande> lignes = detailsCommandeRepository.findAllByCommande_Id(idCommande);

        // regroupement par voyage pour affichage (sans DTO : Map<Voyage, List<DetailsCommande>>)
        Map<Integer, List<DetailsCommande>> lignesParVoyageId = new LinkedHashMap<>();
        for (DetailsCommande dc : lignes) {
            Billet b = dc.getBillet();
            Integer vId = (b != null && b.getVoyage() != null) ? b.getVoyage().getId() : -1;
            lignesParVoyageId.computeIfAbsent(vId, k -> new ArrayList<>()).add(dc);
        }

        // total
        BigDecimal total = detailsCommandeRepository.sumMontantBilletsByCommande(idCommande).orElse(BigDecimal.ZERO);

        model.addAttribute("commande", cmd);
        model.addAttribute("client", client);

        model.addAttribute("voyages", voyages);
        model.addAttribute("voyageSelected", voyageSelected);
        model.addAttribute("idVoyage", idVoyage);

        model.addAttribute("billets", billets);
        model.addAttribute("lignes", lignes);
        model.addAttribute("lignesParVoyageId", lignesParVoyageId);

        model.addAttribute("total", total);

        // paiement
        model.addAttribute("methodes", methodePaiementRepository.findAll());

        return "vente/panier";
    }

    // Ajout multiple de billets (places) dans une commande
    @PostMapping("/commande/{idCommande}/ajouter")
    public String ajouterBillets(
            @PathVariable Integer idCommande,
            @RequestParam("idVoyage") Integer idVoyage,
            @RequestParam(value = "idBillets", required = false) List<Integer> idBillets
    ) {
        if (idVoyage == null) throw new IllegalArgumentException("Voyage obligatoire.");
        if (idBillets == null || idBillets.isEmpty()) {
            return "redirect:/vente/commande/" + idCommande + "?idVoyage=" + idVoyage;
        }

        for (Integer idBillet : idBillets) {
            Billet b = billetRepository.findById(idBillet)
                    .orElseThrow(() -> new IllegalArgumentException("Billet introuvable: " + idBillet));

            // sécurité : billet doit appartenir au voyage choisi
            if (b.getVoyage() == null || !Objects.equals(b.getVoyage().getId(), idVoyage)) {
                throw new IllegalArgumentException("Billet " + idBillet + " n'appartient pas à ce voyage.");
            }

            // déjà dans une commande ?
            if (detailsCommandeRepository.findFirstByBillet_Id(idBillet).isPresent()) {
                // ignore (ou throw) : on ignore pour UX
                continue;
            }

            // déjà payé / réservé ?
            if (b.getStatut() != null && (b.getStatut().equalsIgnoreCase("paye") || b.getStatut().equalsIgnoreCase("reserve"))) {
                continue;
            }

            // on ajoute via ton service (qui fait statut reserve + details_commande + recalcul)
            billetService.ajouterBilletACommande(idCommande, idVoyage, b.getPlace().getId());
        }

        return "redirect:/vente/commande/" + idCommande + "?idVoyage=" + idVoyage;
    }

    // Retirer du panier
    @PostMapping("/commande/{idCommande}/retirer")
    public String retirerBillet(
            @PathVariable Integer idCommande,
            @RequestParam("idBillet") Integer idBillet,
            @RequestParam(value = "idVoyage", required = false) Integer idVoyage
    ) {
        billetService.retirerBilletDeCommande(idCommande, idBillet);
        if (idVoyage != null) {
            return "redirect:/vente/commande/" + idCommande + "?idVoyage=" + idVoyage;
        }
        return "redirect:/vente/commande/" + idCommande;
    }

    // Paiement
    @PostMapping("/commande/{idCommande}/payer")
    public String payer(
            @PathVariable Integer idCommande,
            @RequestParam("montant") BigDecimal montant,
            @RequestParam("idMethodePaiement") Integer idMethodePaiement
    ) {
        paiementService.payerCommande(idCommande, montant, idMethodePaiement);
        return "redirect:/vente/commande/" + idCommande;
    }
}