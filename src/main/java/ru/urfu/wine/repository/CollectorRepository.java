package ru.urfu.wine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.urfu.wine.domain.Collector;

public interface CollectorRepository extends JpaRepository<Collector, Long> {}
