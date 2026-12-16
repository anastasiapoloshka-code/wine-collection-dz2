package ru.urfu.wine.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.urfu.wine.domain.Bottle;
import ru.urfu.wine.domain.Collector;
import ru.urfu.wine.domain.Purchase;
import ru.urfu.wine.domain.Winery;
import ru.urfu.wine.repository.AuthenticityCertificateRepository;
import ru.urfu.wine.repository.BottleRepository;
import ru.urfu.wine.repository.CollectorRepository;
import ru.urfu.wine.repository.PurchaseRepository;
import ru.urfu.wine.repository.WineryRepository;
import ru.urfu.wine.redis.PurchaseRanking.PurchaseRecorded;
import ru.urfu.wine.redis.RedisCacheConfig;
import ru.urfu.wine.web.ApiModels.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CollectionService {
    private final WineryRepository wineries;
    private final CollectorRepository collectors;
    private final BottleRepository bottles;
    private final AuthenticityCertificateRepository certificates;
    private final PurchaseRepository purchases;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;

    public CollectionService(WineryRepository wineries, CollectorRepository collectors,
                             BottleRepository bottles, AuthenticityCertificateRepository certificates,
                             PurchaseRepository purchases, EntityManager entityManager,
                             ApplicationEventPublisher events) {
        this.wineries = wineries;
        this.collectors = collectors;
        this.bottles = bottles;
        this.certificates = certificates;
        this.purchases = purchases;
        this.entityManager = entityManager;
        this.events = events;
    }

    @Cacheable(cacheNames = RedisCacheConfig.WINERIES, key = "'all'")
    public List<WineryView> listWineries() {
        return wineries.findAll(Sort.by("id")).stream().map(WineryView::from).toList();
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.WINERIES, key = "'all'")
    public WineryView createWinery(NewWinery request) {
        return WineryView.from(wineries.save(new Winery(request.name().strip(), request.country().strip())));
    }

    public List<CollectorView> listCollectors() {
        return collectors.findAll(Sort.by("id")).stream().map(CollectorView::from).toList();
    }

    @Transactional
    public CollectorView createCollector(NewCollector request) {
        Collector collector = new Collector(request.fullName().strip(),
                request.email().toLowerCase(Locale.ROOT));
        return CollectorView.from(collectors.save(collector));
    }

    @Transactional
    public BottleView createBottle(NewBottle request) {
        Winery winery = wineries.findById(request.wineryId())
                .orElseThrow(() -> new NotFoundException("Винодельня не найдена"));
        Bottle bottle = new Bottle(winery, request.wineName().strip(), request.vintage(),
                request.volumeMl(), request.certificateNumber().strip(), request.issuedOn());
        return BottleView.from(bottles.saveAndFlush(bottle));
    }

    public BottleView getBottle(long id) {
        return BottleView.from(findBottle(id));
    }

    public CertificateView getCertificate(long bottleId) {
        return certificates.findById(bottleId)
                .map(CertificateView::from)
                .orElseThrow(() -> new NotFoundException("Сертификат бутылки не найден"));
    }

    public CertificateView getCertificateByNumber(String number) {
        return certificates.findByCertificateNumber(number)
                .map(CertificateView::from)
                .orElseThrow(() -> new NotFoundException("Сертификат не найден"));
    }

    public List<BottleView> searchBottles(Long wineryId, Integer vintage, String country) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Bottle> query = builder.createQuery(Bottle.class);
        Root<Bottle> bottle = query.from(Bottle.class);
        bottle.fetch("winery");
        bottle.fetch("certificate");

        List<Predicate> conditions = new ArrayList<>();
        if (wineryId != null) {
            conditions.add(builder.equal(bottle.get("winery").get("id"), wineryId));
        }
        if (vintage != null) {
            conditions.add(builder.equal(bottle.get("vintage"), vintage));
        }
        if (country != null && !country.isBlank()) {
            conditions.add(builder.equal(builder.lower(bottle.get("winery").get("country")),
                    builder.lower(builder.literal(country.strip()))));
        }
        query.select(bottle)
                .where(conditions.toArray(Predicate[]::new))
                .orderBy(builder.asc(bottle.get("id")));

        return entityManager.createQuery(query).getResultList().stream().map(BottleView::from).toList();
    }

    @Transactional
    public PurchaseView createPurchase(NewPurchase request) {
        Collector collector = findCollector(request.collectorId());
        Bottle bottle = findBottle(request.bottleId());
        if (request.purchasedOn().isBefore(bottle.getCertificate().getIssuedOn())) {
            throw new IllegalArgumentException("Дата покупки раньше даты выдачи сертификата");
        }
        Purchase purchase = new Purchase(collector, bottle, request.purchasedOn(), request.price());
        Purchase saved = purchases.saveAndFlush(purchase);
        events.publishEvent(new PurchaseRecorded(saved.getId(), saved.getPrice()));
        return PurchaseView.from(saved);
    }

    public List<PurchaseView> purchasesInPeriod(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("Конец периода раньше его начала");
        }
        return purchases.findInPeriod(from, to).stream().map(PurchaseView::from).toList();
    }

    public PurchaseSummary summarizePurchases(long collectorId) {
        findCollector(collectorId);
        PurchaseRepository.PurchaseTotals totals = purchases.summarize(collectorId);
        return new PurchaseSummary(collectorId, totals.getPurchaseCount(), totals.getTotalPrice());
    }

    private Collector findCollector(long id) {
        return collectors.findById(id)
                .orElseThrow(() -> new NotFoundException("Коллекционер не найден"));
    }

    private Bottle findBottle(long id) {
        return bottles.findById(id)
                .orElseThrow(() -> new NotFoundException("Бутылка не найдена"));
    }
}
