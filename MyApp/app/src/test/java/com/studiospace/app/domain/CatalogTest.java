package com.studiospace.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CatalogTest {
    @Test public void categoriesHaveRanges() {
        assertTrue(Catalog.CATEGORIES.length >= 7);
        assertEquals(400, Catalog.minPrice("Баннер"));
        assertEquals(700, Catalog.maxPrice("Баннер"));
        assertTrue(Catalog.priceRange("Логотип").contains("1 500") || Catalog.priceRange("Логотип").contains("1500"));
    }

    @Test public void defaultPriceIsInRange() {
        for (String category : Catalog.CATEGORIES) {
            int min = Catalog.minPrice(category);
            int max = Catalog.maxPrice(category);
            int value = Catalog.defaultPrice(category);
            if (min == 0) {
                assertEquals(0, value);
            } else {
                assertTrue(value >= min && value <= max);
            }
        }
    }

    @Test public void otherHasNoAutomaticPrice() {
        assertEquals(0, Catalog.minPrice(Catalog.OTHER));
        assertEquals(0, Catalog.defaultPrice(Catalog.OTHER));
        assertEquals("назначает руководитель", Catalog.priceRange(Catalog.OTHER));
    }
}
