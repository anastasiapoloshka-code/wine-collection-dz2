package ru.urfu.wine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.urfu.wine.domain.Winery;

public interface WineryRepository extends JpaRepository<Winery, Long> {}
