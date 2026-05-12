package com.brousse.service;

import com.brousse.model.Client;
import com.brousse.repository.ClientRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ClientService {

    @Autowired
    private ClientRepository clientRepository;

    // =========================
    // CREATE
    // =========================
    public Client create(Client client) {
        if (client == null) throw new IllegalArgumentException("Client obligatoire.");

        String nom = clean(client.getNom());
        String prenom = clean(client.getPrenom());
        String telephone = clean(client.getTelephone());
        String email = cleanNullable(client.getEmail());

        if (nom == null) throw new IllegalArgumentException("Nom obligatoire.");
        if (prenom == null) throw new IllegalArgumentException("Prénom obligatoire.");
        if (telephone == null) throw new IllegalArgumentException("Téléphone obligatoire.");

        client.setNom(nom);
        client.setPrenom(prenom);
        client.setTelephone(telephone);
        client.setEmail(email);

        return clientRepository.save(client);
    }

    // =========================
    // READ
    // =========================
    @Transactional(readOnly = true)
    public Optional<Client> findById(Integer id) {
        return clientRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Client> findAll() {
        return clientRepository.findAll();
    }

    // =========================
    // READ
    // =========================
    @Transactional(readOnly = true)
    public List<Client> findWithFilter(String nom, String prenom, String telephone, String email) {

        if (isBlank(nom) && isBlank(prenom) && isBlank(telephone) && isBlank(email)) {
            return clientRepository.findAll();
        }

        Specification<Client> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            String n = cleanNullable(nom);
            if (n != null) {
                predicates.add(cb.like(cb.lower(root.get("nom")), "%" + n.toLowerCase() + "%"));
            }

            String p = cleanNullable(prenom);
            if (p != null) {
                predicates.add(cb.like(cb.lower(root.get("prenom")), "%" + p.toLowerCase() + "%"));
            }

            String t = cleanNullable(telephone);
            if (t != null) {
                predicates.add(cb.like(root.get("telephone"), "%" + t + "%"));
            }

            String e = cleanNullable(email);
            if (e != null) {
                predicates.add(cb.like(cb.lower(root.get("email")), "%" + e.toLowerCase() + "%"));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return clientRepository.findAll(spec);
    }

    // =========================
    // UPDATE
    // =========================
    public Client update(Integer id, Client clientDetails) {
        if (clientDetails == null) throw new IllegalArgumentException("Données client obligatoires.");

        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Client non trouvé avec l'id: " + id));

        String nom = clientDetails.getNom() != null ? clean(clientDetails.getNom()) : null;
        String prenom = clientDetails.getPrenom() != null ? clean(clientDetails.getPrenom()) : null;
        String telephone = clientDetails.getTelephone() != null ? clean(clientDetails.getTelephone()) : null;
        String email = clientDetails.getEmail() != null ? cleanNullable(clientDetails.getEmail()) : null;

        if (nom != null) client.setNom(nom);
        if (prenom != null) client.setPrenom(prenom);
        if (telephone != null) client.setTelephone(telephone);
        if (clientDetails.getEmail() != null) client.setEmail(email); // si envoyé vide => null (ok)

        if (client.getNom() == null) throw new IllegalArgumentException("Nom obligatoire.");
        if (client.getPrenom() == null) throw new IllegalArgumentException("Prénom obligatoire.");
        if (client.getTelephone() == null) throw new IllegalArgumentException("Téléphone obligatoire.");

        return clientRepository.save(client);
    }

    // =========================
    // DELETE
    // =========================
    public void delete(Integer id) {
        if (!clientRepository.existsById(id)) {
            throw new IllegalArgumentException("Client introuvable.");
        }
        clientRepository.deleteById(id);
    }

    // =========================
    // UTILS
    // =========================
    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }

    private String cleanNullable(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }
}