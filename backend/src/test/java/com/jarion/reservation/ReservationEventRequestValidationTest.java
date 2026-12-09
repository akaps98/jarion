package com.jarion.reservation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import com.jarion.reservation.vo.Event.ReservationEventCreateVO;
import com.jarion.reservation.vo.Event.ReservationEventDayVO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class ReservationEventRequestValidationTest {
    private static final ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
    private static final Validator validator = factory.getValidator();

    @AfterAll
    static void closeFactory() { factory.close(); }

    @Test
    void acceptsCompleteRequest() {
        assertTrue(validator.validate(request("행사", 3, 4, day("2026-12-05"))).isEmpty());
    }

    @Test
    void rejectsBlankFieldsInvalidDimensionsAndEmptyDays() {
        var request = request(" ", 0, 61);
        request.setLocation("");
        Set<String> fields = validator.validate(request).stream()
                .map(error -> error.getPropertyPath().toString()).collect(Collectors.toSet());
        assertTrue(fields.containsAll(List.of("eventName", "location", "boothRows", "boothCols", "days")));
    }

    @Test
    void validatesRequiredFieldsInsideDays() {
        var day = day("2026-12-05");
        day.setEventDate(null);
        day.setOpenTime(null);
        day.setCloseTime(null);
        var request = request("행사", 1, 1, day);
        Set<String> fields = validator.validate(request).stream()
                .map(error -> error.getPropertyPath().toString()).collect(Collectors.toSet());
        assertTrue(fields.containsAll(List.of("days[0].eventDate", "days[0].openTime", "days[0].closeTime")));
    }

    private static ReservationEventCreateVO request(String name, int rows, int cols, ReservationEventDayVO... days) {
        ReservationEventCreateVO request = new ReservationEventCreateVO();
        request.setEventName(name);
        request.setLocation("테스트 장소");
        request.setBoothRows(rows);
        request.setBoothCols(cols);
        request.setDays(List.of(days));
        return request;
    }

    private static ReservationEventDayVO day(String date) {
        ReservationEventDayVO day = new ReservationEventDayVO();
        day.setEventDate(LocalDate.parse(date));
        day.setOpenTime(LocalTime.of(10, 0));
        day.setCloseTime(LocalTime.of(18, 0));
        return day;
    }
}
