package dk.via.pro3.station3.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Tray {

    @Id
    private Integer trayId;

    private String partType;
    private LocalDateTime receivedAt;

    @OneToMany(mappedBy = "tray", cascade = CascadeType.ALL)
    private List<Part> parts = new ArrayList<>();
}
