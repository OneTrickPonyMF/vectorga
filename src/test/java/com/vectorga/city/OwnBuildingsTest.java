package com.vectorga.city;

import static org.junit.Assert.assertEquals;

import com.vectorga.city.Furnishing.Room;
import java.util.Optional;
import org.junit.Test;

public class OwnBuildingsTest {
    @Test
    public void typeOfRecognisesOwnBuildings() {
        assertEquals(Optional.of("hospital"), OwnBuildings.typeOf("vectorga:hospital10"));
        assertEquals(Optional.of("farmacia"), OwnBuildings.typeOf("vectorga:farmacia"));
        assertEquals(Optional.of("supermercado"), OwnBuildings.typeOf("vectorga:supermercado01"));
        assertEquals(Optional.empty(), OwnBuildings.typeOf("vectorga:hospital"));
        assertEquals(Optional.empty(), OwnBuildings.typeOf("lostcities:building1"));
        assertEquals(Optional.empty(), OwnBuildings.typeOf(null));
    }

    @Test
    public void roomPerFloor() {
        assertEquals(Room.HOSPITAL_GUARDIA, OwnBuildings.room("hospital", 0));
        assertEquals(Room.HOSPITAL_SALA, OwnBuildings.room("hospital", 3));
        assertEquals(Room.FARMACIA, OwnBuildings.room("farmacia", 0));
        assertEquals(Room.ARMERIA, OwnBuildings.room("armeria", -1));
        assertEquals(Room.ESTACIONAMIENTO, OwnBuildings.room("estacionamiento", 2));
        assertEquals(Room.COMISARIA, OwnBuildings.room("comisaria", 1));
    }
}
