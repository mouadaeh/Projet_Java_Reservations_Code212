package ma.uca.code212;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ServiceReservations {
    private final Map<String, String> catalogue = Map.of(
        "CAM-01", "Caméra", "VR-01", "Casque VR", "3D-01", "Imprimante 3D"
    );
    private final List<Reservation> reservations = new ArrayList<>();
    private long prochainId = 1;

    public Map<String, String> catalogue() {
        return catalogue;
    }

    public synchronized Reservation reserver(String code, String demandeur,
                                              LocalDateTime debut, LocalDateTime fin) {
        if (code == null || !catalogue.containsKey(code)) {
            throw new IllegalArgumentException("Matériel inconnu");
        }

        var nouvelle = new Reservation(prochainId, code, demandeur, debut, fin);
        if (reservations.stream().anyMatch(nouvelle::chevauche)) {
            throw new IllegalStateException("Créneau déjà occupé");
        }

        reservations.add(nouvelle);
        prochainId++;
        return nouvelle;
    }

    public synchronized boolean annuler(long id) {
        return reservations.removeIf(reservation -> reservation.id() == id);
    }

    public synchronized List<Reservation> lister() {
        return List.copyOf(reservations);
    }

    public synchronized List<Reservation> reservationsDe(String code) {
        return reservations.stream()
            .filter(reservation -> reservation.materiel().equals(code))
            .toList();
    }

    public synchronized List<Reservation> rechercher(String code, String demandeur,
                                                     LocalDateTime aPartirDe) {
        if (code != null && !catalogue.containsKey(code)) {
            throw new IllegalArgumentException("Matériel inconnu");
        }
        String filtre = null;
        if (demandeur != null) {
            String nettoye = demandeur.trim().toLowerCase();
            if (!nettoye.isEmpty()) {
                filtre = nettoye;
            }
        }
        List<Reservation> resultat = new ArrayList<>();
        for (Reservation r : reservations) {
            if (code != null && !r.materiel().equals(code)) {
                continue;
            }
            if (filtre != null && !r.demandeur().toLowerCase().contains(filtre)) {
                continue;
            }
            if (aPartirDe != null && r.fin().isBefore(aPartirDe)) {
                continue;
            }
            resultat.add(r);
        }
        return List.copyOf(resultat);
    }

    public synchronized Map<String, Long> statistiquesParMateriel() {
        Map<String, Long> stats = new LinkedHashMap<>();
        for (String code : catalogue.keySet()) {
            stats.put(code, 0L);
        }
        for (Reservation r : reservations) {
            stats.merge(r.materiel(), 1L, Long::sum);
        }
        return Map.copyOf(stats);
    }
}
