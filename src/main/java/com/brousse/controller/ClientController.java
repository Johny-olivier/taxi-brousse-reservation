package com.brousse.controller;

import com.brousse.model.Client;
import com.brousse.service.ClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/clients")
public class ClientController {

    @Autowired
    private ClientService clientService;

    // =========================
    // LIST
    // =========================
    @GetMapping
    public String list(
            @RequestParam(required = false) String nom,
            @RequestParam(required = false) String prenom,
            @RequestParam(required = false) String telephone,
            @RequestParam(required = false) String email,
            Model model
    ) {
        List<Client> clients = clientService.findWithFilter(nom, prenom, telephone, email);

        model.addAttribute("clients", clients);

        model.addAttribute("nom", nom);
        model.addAttribute("prenom", prenom);
        model.addAttribute("telephone", telephone);
        model.addAttribute("email", email);

        return "clients/list";
    }

    // =========================
    // DETAIL
    // =========================
    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        Client client = clientService.findById(id).orElse(null);
        if (client == null) return "redirect:/clients";
        model.addAttribute("client", client);
        return "clients/detail";
    }

    // =========================
    // CREATE FORM
    // =========================
    @GetMapping("/create")
    public String showCreateForm() {
        return "clients/create";
    }

    // =========================
    // CREATE POST
    // =========================
    @PostMapping
    public String create(
            @RequestParam String nom,
            @RequestParam String prenom,
            @RequestParam String telephone, // ✅ obligatoire (DB NOT NULL)
            @RequestParam(required = false) String email,
            Model model
    ) {
        try {
            Client client = new Client();
            client.setNom(nom);
            client.setPrenom(prenom);
            client.setTelephone(telephone);
            client.setEmail(email);

            Client saved = clientService.create(client);
            return "redirect:/clients/" + saved.getId();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());

            model.addAttribute("nom", nom);
            model.addAttribute("prenom", prenom);
            model.addAttribute("telephone", telephone);
            model.addAttribute("email", email);

            return "clients/create";
        }
    }

    // =========================
    // EDIT FORM
    // =========================
    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Integer id, Model model) {
        Client client = clientService.findById(id).orElse(null);
        if (client == null) return "redirect:/clients";

        model.addAttribute("clientId", id);
        model.addAttribute("nom", client.getNom());
        model.addAttribute("prenom", client.getPrenom());
        model.addAttribute("telephone", client.getTelephone());
        model.addAttribute("email", client.getEmail());

        return "clients/edit";
    }

    // =========================
    // UPDATE POST
    // =========================
    @PostMapping("/{id}")
    public String update(
            @PathVariable Integer id,
            @RequestParam(required = false) String nom,
            @RequestParam(required = false) String prenom,
            @RequestParam(required = false) String telephone,
            @RequestParam(required = false) String email,
            Model model
    ) {
        try {
            Client clientDetails = new Client();
            clientDetails.setNom(nom);
            clientDetails.setPrenom(prenom);
            clientDetails.setTelephone(telephone);
            clientDetails.setEmail(email);

            clientService.update(id, clientDetails);
            return "redirect:/clients/" + id;
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());

            model.addAttribute("clientId", id);
            model.addAttribute("nom", nom);
            model.addAttribute("prenom", prenom);
            model.addAttribute("telephone", telephone);
            model.addAttribute("email", email);

            return "clients/edit";
        }
    }

    // =========================
    // DELETE
    // =========================
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id) {
        clientService.delete(id);
        return "redirect:/clients";
    }
}