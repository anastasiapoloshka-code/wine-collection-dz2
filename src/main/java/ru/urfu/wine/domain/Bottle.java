package ru.urfu.wine.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Bottle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "winery_id", nullable = false)
    private Winery winery;

    @Column(nullable = false, length = 120)
    private String wineName;

    @Column(nullable = false)
    private int vintage;

    @Column(nullable = false)
    private int volumeMl;

    @OneToOne(mappedBy = "bottle", optional = false, cascade = CascadeType.PERSIST)
    private AuthenticityCertificate certificate;

    protected Bottle() {}

    public Bottle(Winery winery, String wineName, int vintage, int volumeMl,
                  String certificateNumber, LocalDate issuedOn) {
        this.winery = winery;
        this.wineName = wineName;
        this.vintage = vintage;
        this.volumeMl = volumeMl;
        this.certificate = new AuthenticityCertificate(this, certificateNumber, issuedOn);
    }

    public Long getId() { return id; }
    public Winery getWinery() { return winery; }
    public String getWineName() { return wineName; }
    public int getVintage() { return vintage; }
    public int getVolumeMl() { return volumeMl; }
    public AuthenticityCertificate getCertificate() { return certificate; }
}
