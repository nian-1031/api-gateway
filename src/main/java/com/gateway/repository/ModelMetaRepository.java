package com.gateway.repository;

import com.gateway.entity.ModelMeta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ModelMetaRepository extends JpaRepository<ModelMeta, Long> {
    Optional<ModelMeta> findByName(String name);
    List<ModelMeta> findByEnabledOrderBySortOrderDesc(Integer enabled);
    List<ModelMeta> findByTypeAndEnabledOrderBySortOrderDesc(String type, Integer enabled);
}
