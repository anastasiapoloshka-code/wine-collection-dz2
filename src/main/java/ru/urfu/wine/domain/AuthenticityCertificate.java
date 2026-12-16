package ru.urfu.wine.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class AuthenticityCertificate {
    @Id
    @Column(name = "bottle_id")
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bottle_id")
    private Bottle bottle;

    @Column(nullable = false, unique = true, length = 40)
    private String certificateNumber;

    @Column(nullable = false)
    private LocalDate issuedOn;

    protected AuthenticityCertificate() {}

    AuthenticityCertificate(Bottle bottle, String certificateNumber, LocalDate issuedOn) {
        this.bottle = bottle;
        this.certificateNumber = certificateNumber;
        this.issuedOn = issuedOn;
    }

    public String getCertificateNumber() { return certificateNumber; }
    public LocalDate getIssuedOn() { return issuedOn; }
}
