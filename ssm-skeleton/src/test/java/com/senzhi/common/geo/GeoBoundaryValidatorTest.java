package com.senzhi.common.geo;

import com.senzhi.common.result.BusinessException;
import org.junit.Test;

public class GeoBoundaryValidatorTest {
    @Test
    public void acceptsClosedPolygonAndCircle() {
        GeoBoundaryValidator.validate("POLYGON",
                "{\"coordinates\":[[116.0,40.0],[116.1,40.0],[116.1,40.1],[116.0,40.0]]}");
        GeoBoundaryValidator.validate("CIRCLE",
                "{\"center\":[116.0,40.0],\"radiusM\":500}");
    }

    @Test(expected = BusinessException.class)
    public void rejectsUnclosedPolygon() {
        GeoBoundaryValidator.validate("POLYGON",
                "{\"coordinates\":[[116.0,40.0],[116.1,40.0],[116.1,40.1],[116.0,40.1]]}");
    }

    @Test(expected = BusinessException.class)
    public void rejectsSelfIntersection() {
        GeoBoundaryValidator.validate("POLYGON",
                "{\"coordinates\":[[116.0,40.0],[116.1,40.1],[116.0,40.1],[116.1,40.0],[116.0,40.0]]}");
    }

    @Test(expected = BusinessException.class)
    public void rejectsInvalidCoordinate() {
        GeoBoundaryValidator.validate("CIRCLE",
                "{\"center\":[181.0,40.0],\"radiusM\":500}");
    }

    @Test(expected = BusinessException.class)
    public void rejectsZeroArea() {
        GeoBoundaryValidator.validate("POLYGON",
                "{\"coordinates\":[[116.0,40.0],[116.1,40.0],[116.2,40.0],[116.0,40.0]]}");
    }
}
