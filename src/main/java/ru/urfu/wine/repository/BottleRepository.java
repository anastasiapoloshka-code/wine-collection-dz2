package ru.urfu.wine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.urfu.wine.domain.Bottle;

public interface BottleRepository extends JpaRepository<Bottle, Long> {}
