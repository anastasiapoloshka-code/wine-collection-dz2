package ru.urfu.wine.web;

import jakarta.validation.constraints.*;
import ru.urfu.wine.domain.AuthenticityCertificate;
import ru.urfu.wine.domain.Bottle;
import ru.urfu.wine.domain.Collector;
import ru.urfu.wine.domain.Purchase;
import ru.urfu.wine.domain.Winery;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ApiModels {
    private ApiModels() {}

    public record NewWinery(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 80) String country) {}

    public record NewCollector(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email) {}

    public record NewBottle(
            @NotNull @Positive Long wineryId,
            @NotBlank @Size(max = 120) String wineName,
            @NotNull @Min(1800) @Max(2100) Integer vintage,
            @NotNull @Positive Integer volumeMl,
            @NotBlank @Size(max = 40) String certificateNumber,
            @NotNull @PastOrPresent LocalDate issuedOn) {}

    public record NewPurchase(
            @NotNull @Positive Long collectorId,
            @NotNull @Positive Long bottleId,
            @NotNull @PastOrPresent LocalDate purchasedOn,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal price) {}

    public record WineryView(long id, String name, String country) {
        public static WineryView from(Winery winery) {
            return new WineryView(winery.getId(), winery.getName(), winery.getCountry());
        }
    }

    public record CollectorView(long id, String fullName, String email) {
        public static CollectorView from(Collector collector) {
            return new CollectorView(collector.getId(), collector.getFullName(), collector.getEmail());
        }
    }

    public record CertificateView(String certificateNumber, LocalDate issuedOn) {
        public static CertificateView from(AuthenticityCertificate certificate) {
            return new CertificateView(certificate.getCertificateNumber(), certificate.getIssuedOn());
        }
    }

    public record BottleView(long id, String wineName, int vintage, int volumeMl,
                             WineryView winery, CertificateView certificate) {
        public static BottleView from(Bottle bottle) {
            return new BottleView(bottle.getId(), bottle.getWineName(), bottle.getVintage(),
                    bottle.getVolumeMl(), WineryView.from(bottle.getWinery()),
                    CertificateView.from(bottle.getCertificate()));
        }
    }

    public record PurchaseView(long id, long collectorId, String collectorName, long wineryId,
                               String wineryName, long bottleId, String wineName,
                               LocalDate purchasedOn, BigDecimal price) {
        public static PurchaseView from(Purchase purchase) {
            return new PurchaseView(purchase.getId(), purchase.getCollector().getId(),
                    purchase.getCollector().getFullName(), purchase.getWinery().getId(),
                    purchase.getWinery().getName(), purchase.getBottle().getId(),
                    purchase.getBottle().getWineName(), purchase.getPurchasedOn(), purchase.getPrice());
        }
    }

    public record PurchaseSummary(long collectorId, long purchaseCount, BigDecimal totalPrice) {}

    public record BottleViewCount(long bottleId, long views) {}

    public record RankedPurchase(long purchaseId, String wineName, String wineryName, BigDecimal price) {
        public static RankedPurchase from(Purchase purchase) {
            return new RankedPurchase(purchase.getId(), purchase.getBottle().getWineName(),
                    purchase.getWinery().getName(), purchase.getPrice());
        }
    }

    public record PurchasePlace(long purchaseId, long place) {}
}
