package com.jarion.reservation;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationMapperConfigurationTest {
    @Test
    void loadsSplitReservationStatements() throws Exception {
        Configuration configuration = new Configuration();
        for (String file : new String[]{"reservationEvent.xml", "reservationBooth.xml", "reservationQuery.xml"}) {
            String resource = "mapper/reservation/" + file;
            try (InputStream input = Resources.getResourceAsStream(resource)) {
                new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
            }
        }

        for (String statement : new String[]{
                "reservationEvent.insertEvent", "reservationEvent.insertEventDay",
                "reservationEvent.selectEvents", "reservationEvent.selectEventById", "reservationEvent.selectEventDays",
                "reservationBooth.insertBooth", "reservationBooth.selectEventBoothsByDate",
                "reservation.selectReservationOfOccupancy", "reservation.selectReservationTarget",
                "reservation.countConflictingSlots", "reservation.insertReservation", "reservation.insertReservationSlot"
        }) {
            assertTrue(configuration.hasStatement(statement), statement);
        }
    }
}
