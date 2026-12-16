package ma.uca.code212;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceReservationsTest {
    private final ServiceReservations service = new ServiceReservations();
    private final LocalDateTime debut = LocalDateTime.of(2026, 12, 15, 9, 0);

    @Test
    void reservationValideApparaitDansLaListe() {
        var reservation = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertEquals(1, service.lister().size());
        assertEquals(reservation, service.lister().get(0));
    }

    @Test
    void chevauchementPourLeMemeMaterielEstRefuse() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertThrows(IllegalStateException.class, () ->
            service.reserver("CAM-01", "Equipe B", debut.plusMinutes(30), debut.plusHours(2)));
    }

    @Test
    void creneauxAdjacentsSontAutorises() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("CAM-01", "Equipe B", debut.plusHours(1), debut.plusHours(2));
        assertEquals(2, service.lister().size());
    }

    @Test
    void materielsDistinctsPeuventEtreReservesEnMemeTemps() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));
        assertEquals(2, service.lister().size());
    }

    @Test
    void annulerLibereLeCreneau() {
        var reservation = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertTrue(service.annuler(reservation.id()));
        assertFalse(service.annuler(reservation.id()));
        assertDoesNotThrow(() -> service.reserver("CAM-01", "Equipe B", debut, debut.plusHours(1)));
    }

    @Test
    void refuseUnMaterielInconnu() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("INCONNU", "Equipe A", debut, debut.plusHours(1)));
    }

    @Test
    void refuseUnCreneauSansDuree() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("CAM-01", "Equipe A", debut, debut));
    }

    @Test
    void refuseUnDemandeurVide() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("CAM-01", " ", debut, debut.plusHours(1)));
    }

    @Test
    void reservationsDeExclutLesAutresMateriels() {
        var camera = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));

        var resultat = service.reservationsDe("CAM-01");

        assertEquals(1, resultat.size());
        assertEquals(camera, resultat.get(0));
    }

    @Test
    void reservationsDeRetourneUneListeVideSansReservation() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));

        assertTrue(service.reservationsDe("3D-01").isEmpty());
    }

    @Test
    void rechercherFiltreParCodeDemandeurEtDate() {
        var cible = service.reserver("CAM-01", "Equipe Alpha", debut.plusHours(2), debut.plusHours(3));
        service.reserver("CAM-01", "Equipe Alpha", debut, debut.plusHours(1));
        service.reserver("CAM-01", "Equipe Beta", debut.plusHours(3), debut.plusHours(4));
        service.reserver("VR-01", "Equipe Alpha", debut.plusHours(2), debut.plusHours(3));

        var resultat = service.rechercher("CAM-01", "  alpha ", debut.plusHours(1).plusMinutes(30));

        assertEquals(1, resultat.size());
        assertEquals(cible, resultat.get(0));
    }

    @Test
    void rechercherSansFiltresRetourneToutesLesReservations() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));

        assertEquals(2, service.rechercher(null, "   ", null).size());
        assertEquals(1, service.rechercher("CAM-01", null, null).size());
    }

    @Test
    void rechercherRefuseUnMaterielInconnu() {
        assertThrows(IllegalArgumentException.class, () ->
            service.rechercher("INCONNU", null, null));
    }

    @Test
    void statistiquesParMaterielCompteLesReservations() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("CAM-01", "Equipe B", debut.plusHours(1), debut.plusHours(2));
        service.reserver("VR-01", "Equipe C", debut, debut.plusHours(1));

        var stats = service.statistiquesParMateriel();

        assertEquals(2L, stats.get("CAM-01"));
        assertEquals(1L, stats.get("VR-01"));
        assertEquals(0L, stats.get("3D-01"));
    }
}
