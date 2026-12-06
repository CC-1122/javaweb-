package com.senzhi.entity;

/** Maintenance view of a species, including its optimistic lock version. */
public class CatalogSpecies extends BizSpecies {
    private Integer catalogVersion;

    public Integer getCatalogVersion() { return catalogVersion; }
    public void setCatalogVersion(Integer catalogVersion) { this.catalogVersion = catalogVersion; }
}
