package ru.urfu.wine.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Purchase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collector_id", nullable = false)
    private Collector collector;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "winery_id", nullable = false)
    private Winery winery;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bottle_id", nullable = false, unique = true)
    private Bottle bottle;

    @Column(nullable = false)
    private LocalDate purchasedOn;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    protected Purchase() {}

    public Purchase(Collector collector, Bottle bottle, LocalDate purchasedOn, BigDecimal price) {
        this.collector = collector;
        this.winery = bottle.getWinery();
        this.bottle = bottle;
        this.purchasedOn = purchasedOn;
        this.price = price;
    }

    public Long getId() { return id; }
    public Collector getCollector() { return collector; }
    public Winery getWinery() { return winery; }
    public Bottle getBottle() { return bottle; }
    public LocalDate getPurchasedOn() { return purchasedOn; }
    public BigDecimal getPrice() { return price; }
}
