package com.senzhi.mapper;

import com.senzhi.entity.CatalogRevision;
import com.senzhi.entity.CatalogSpecies;
import com.senzhi.entity.TaxonNode;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CatalogMaintenanceMapper {
    List<TaxonNode> lockTaxonomy();
    int updateTaxon(TaxonNode node);
    int setHasSpecies(@Param("taxonId") Integer taxonId, @Param("hasSpecies") int hasSpecies);
    int countSpeciesAtTaxon(@Param("taxonId") Integer taxonId);
    int syncSpeciesNames(TaxonNode node);

    List<CatalogSpecies> selectSpecies(@Param("keyword") String keyword);
    CatalogSpecies selectSpeciesForUpdate(@Param("speciesId") Integer speciesId);
    int updateSpecies(CatalogSpecies species);
    int archiveSpecies(@Param("speciesId") Integer speciesId, @Param("version") Integer version);

    List<CatalogRevision> selectRevisions(@Param("proposerId") Integer proposerId,
                                          @Param("status") String status);
    CatalogRevision selectRevisionForUpdate(@Param("revisionId") Integer revisionId);
    int insertRevision(CatalogRevision revision);
    int applyRevision(CatalogRevision revision);
    int recordDecision(CatalogRevision revision);
}
