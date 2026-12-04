package com.fci.employee.repository;

import com.fci.employee.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface StoreRepository extends JpaRepository<Store, Long> {

    List<Store> findAllByIdIn(Collection<Long> ids);
}