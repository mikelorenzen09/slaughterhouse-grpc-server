package dk.via.pro3.station2;

import dk.via.pro3.station2.dto.PartDTO;
import dk.via.pro3.station2.dto.TrayDTO;
import dk.via.pro3.station2.model.Part;
import dk.via.pro3.station2.model.Tray;
import dk.via.pro3.station2.repository.PartRepository;
import dk.via.pro3.station2.repository.TrayRepository;
import dk.via.pro3.station2.service.CuttingServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CuttingServiceTests {
    private final TrayRepository trayRepository = mock(TrayRepository.class);
    private final PartRepository partRepository = mock(PartRepository.class);
    private final CuttingServiceImpl service = new CuttingServiceImpl(trayRepository, partRepository);

    @Test
    void newTrayIsOpenEmptyAndTypeIsUppercase() {
        when(trayRepository.save(any(Tray.class))).thenAnswer(call -> {
            Tray t = call.getArgument(0);
            t.setTrayId(1);
            return t;
        });

        TrayDTO created = service.createTray(new TrayDTO(null, " leg ", new BigDecimal("20"), null, false));

        assertThat(created.trayId()).isEqualTo(1);
        assertThat(created.partType()).isEqualTo("LEG");
        assertThat(created.currentWeightKg()).isEqualByComparingTo("0");
        assertThat(created.closed()).isFalse();
    }

    @Test
    void invalidTrayIsRejected() {
        for (TrayDTO bad : List.of(
                new TrayDTO(null, null, BigDecimal.TEN, null, false),
                new TrayDTO(null, " ", BigDecimal.TEN, null, false),
                new TrayDTO(null, "LEG", null, null, false),
                new TrayDTO(null, "LEG", BigDecimal.ZERO, null, false),
                new TrayDTO(null, "LEG", new BigDecimal("-5"), null, false))) {
            assertStatus(() -> service.createTray(bad), HttpStatus.BAD_REQUEST);
        }
        verifyNoInteractions(trayRepository);
    }

    @Test
    void partIsAddedAndTrayWeightGoesUp() {
        Tray tray = tray(1, "LEG", "20", "5", false);
        when(trayRepository.findByTrayId(1)).thenReturn(Optional.of(tray));
        when(partRepository.save(any(Part.class))).thenAnswer(call -> {
            Part p = call.getArgument(0);
            p.setPartId(7);
            return p;
        });

        PartDTO saved = service.registerPart(new PartDTO(null, "DK-1", "leg", new BigDecimal("4.250"), 1));

        assertThat(saved).isEqualTo(new PartDTO(7, "DK-1", "LEG", new BigDecimal("4.250"), 1));
        assertThat(tray.getCurrentWeightKg()).isEqualByComparingTo("9.25");
        verify(trayRepository).save(tray);
    }

    @Test
    void trayCanBeFilledExactlyToMax() {
        Tray tray = tray(1, "LEG", "20", "15", false);
        when(trayRepository.findByTrayId(1)).thenReturn(Optional.of(tray));
        when(partRepository.save(any(Part.class))).thenAnswer(call -> call.getArgument(0));

        service.registerPart(new PartDTO(null, "DK-1", "LEG", new BigDecimal("5"), 1));

        assertThat(tray.getCurrentWeightKg()).isEqualByComparingTo("20");
    }

    @Test
    void wrongPartTypeIsRejected() {
        when(trayRepository.findByTrayId(1)).thenReturn(Optional.of(tray(1, "LEG", "20", "0", false)));

        assertStatus(() -> service.registerPart(new PartDTO(null, "DK-1", "HEAD", BigDecimal.ONE, 1)),
                HttpStatus.BAD_REQUEST);
        verify(partRepository, never()).save(any());
    }

    @Test
    void tooHeavyPartIsRejected() {
        Tray tray = tray(1, "LEG", "20", "18", false);
        when(trayRepository.findByTrayId(1)).thenReturn(Optional.of(tray));

        assertStatus(() -> service.registerPart(new PartDTO(null, "DK-1", "LEG", new BigDecimal("2.001"), 1)),
                HttpStatus.CONFLICT);
        verify(partRepository, never()).save(any());
        assertThat(tray.getCurrentWeightKg()).isEqualByComparingTo("18");
    }

    @Test
    void cantAddPartToClosedTray() {
        when(trayRepository.findByTrayId(1)).thenReturn(Optional.of(tray(1, "LEG", "20", "5", true)));

        assertStatus(() -> service.registerPart(new PartDTO(null, "DK-1", "LEG", BigDecimal.ONE, 1)),
                HttpStatus.CONFLICT);
        verify(partRepository, never()).save(any());
    }

    @Test
    void unknownTrayGives404() {
        when(trayRepository.findByTrayId(99)).thenReturn(Optional.empty());

        assertStatus(() -> service.registerPart(new PartDTO(null, "DK-1", "LEG", BigDecimal.ONE, 99)),
                HttpStatus.NOT_FOUND);
        assertStatus(() -> service.closeTray(99), HttpStatus.NOT_FOUND);
    }

    @Test
    void invalidPartIsRejected() {
        for (PartDTO bad : List.of(
                new PartDTO(null, null, "LEG", BigDecimal.ONE, 1),
                new PartDTO(null, " ", "LEG", BigDecimal.ONE, 1),
                new PartDTO(null, "DK-1", null, BigDecimal.ONE, 1),
                new PartDTO(null, "DK-1", "LEG", null, 1),
                new PartDTO(null, "DK-1", "LEG", BigDecimal.ZERO, 1),
                new PartDTO(null, "DK-1", "LEG", new BigDecimal("-1"), 1),
                new PartDTO(null, "DK-1", "LEG", BigDecimal.ONE, null),
                new PartDTO(null, "X".repeat(256), "LEG", BigDecimal.ONE, 1))) {
            assertStatus(() -> service.registerPart(bad), HttpStatus.BAD_REQUEST);
        }
        verifyNoInteractions(trayRepository, partRepository);
    }

    @Test
    void closingTrayMarksItClosedButNotSentYet() {
        Tray tray = tray(1, "LEG", "20", "5", false);
        when(trayRepository.findByTrayId(1)).thenReturn(Optional.of(tray));
        when(trayRepository.save(tray)).thenReturn(tray);

        TrayDTO closed = service.closeTray(1);

        assertThat(closed.closed()).isTrue();
        assertThat(tray.isPublished()).isFalse();
    }

    @Test
    void cantCloseEmptyOrAlreadyClosedTray() {
        when(trayRepository.findByTrayId(1)).thenReturn(Optional.of(tray(1, "LEG", "20", "0", false)));
        when(trayRepository.findByTrayId(2)).thenReturn(Optional.of(tray(2, "LEG", "20", "5", true)));

        assertStatus(() -> service.closeTray(1), HttpStatus.CONFLICT);
        assertStatus(() -> service.closeTray(2), HttpStatus.CONFLICT);
        verify(trayRepository, never()).save(any());
    }

    @Test
    void partsOfMissingTrayIsNull() {
        when(trayRepository.existsById(5)).thenReturn(false);

        assertThat(service.getPartsInTray(5)).isNull();
    }

    private static Tray tray(int id, String type, String max, String current, boolean closed) {
        Tray tray = new Tray();
        tray.setTrayId(id);
        tray.setPartType(type);
        tray.setMaxCapacityKg(new BigDecimal(max));
        tray.setCurrentWeightKg(new BigDecimal(current));
        tray.setClosed(closed);
        return tray;
    }

    private static void assertStatus(Runnable call, HttpStatus status) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(status));
    }
}
