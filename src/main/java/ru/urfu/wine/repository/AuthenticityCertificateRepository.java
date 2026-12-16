package ru.urfu.wine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.urfu.wine.domain.AuthenticityCertificate;

import java.util.Optional;

public interface AuthenticityCertificateRepository extends JpaRepository<AuthenticityCertificate, Long> {
    Optional<AuthenticityCertificate> findByCertificateNumber(String certificateNumber);
}
