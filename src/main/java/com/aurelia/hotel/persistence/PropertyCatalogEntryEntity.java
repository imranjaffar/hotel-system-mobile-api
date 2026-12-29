package com.aurelia.hotel.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
        name = "property_catalog_entries",
        indexes = {
                @Index(
                        name = "idx_catalog_category_order",
                        columnList = "category,sort_order"
                )
        },
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_catalog_owner_category_key",
                        columnNames = {"owner_id", "category", "item_key"}
                )
        }
)
public class PropertyCatalogEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String ownerId;
    private String category;
    private String itemKey;
    private String textValue;
    private String textValue2;

    private BigDecimal decimalValue;
    private BigDecimal decimalValue2;

    private Integer integerValue;
    private Integer integerValue2;

    private Boolean booleanValue;
    private int sortOrder;

    protected PropertyCatalogEntryEntity() {
    }

    public PropertyCatalogEntryEntity(
            String ownerId,
            String category,
            String itemKey,
            String textValue,
            String textValue2,
            BigDecimal decimalValue,
            BigDecimal decimalValue2,
            Integer integerValue,
            Integer integerValue2,
            Boolean booleanValue,
            int sortOrder) {

        this.ownerId = ownerId;
        this.category = category;
        this.itemKey = itemKey;
        this.textValue = textValue;
        this.textValue2 = textValue2;
        this.decimalValue = decimalValue;
        this.decimalValue2 = decimalValue2;
        this.integerValue = integerValue;
        this.integerValue2 = integerValue2;
        this.booleanValue = booleanValue;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public String getOwnerId() { return ownerId; }
    public String getCategory() { return category; }
    public String getItemKey() { return itemKey; }
    public String getTextValue() { return textValue; }
    public String getTextValue2() { return textValue2; }
    public BigDecimal getDecimalValue() { return decimalValue; }
    public BigDecimal getDecimalValue2() { return decimalValue2; }
    public Integer getIntegerValue() { return integerValue; }
    public Integer getIntegerValue2() { return integerValue2; }
    public Boolean getBooleanValue() { return booleanValue; }
    public int getSortOrder() { return sortOrder; }
}
