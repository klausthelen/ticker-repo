package com.example.ticker.repository;

import com.example.ticker.model.TickerData;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TickerRepository extends CrudRepository<TickerData, String> {
}
