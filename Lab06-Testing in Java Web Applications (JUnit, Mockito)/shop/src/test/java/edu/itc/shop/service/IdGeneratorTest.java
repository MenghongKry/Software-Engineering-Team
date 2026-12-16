package edu.itc.shop.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("IdGenerator")
class IdGeneratorTest {

    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("ORD-[0-9A-Z]{8}");
    private static final Set<String> SEEN_IDS = ConcurrentHashMap.newKeySet();

    private final IdGenerator generator = new IdGenerator();

    @RepeatedTest(value = 200, name = "id {currentRepetition}/{totalRepetitions}")
    void generatesUniqueFormattedOrderIds(RepetitionInfo info) {
        String id = generator.nextOrderId();

        assertThat(id)
            .as("repetition %d/%d format", info.getCurrentRepetition(), info.getTotalRepetitions())
            .matches(ORDER_ID_PATTERN);

        boolean isUnique = SEEN_IDS.add(id);
        assertThat(isUnique)
            .as("duplicate id %s at repetition %d/%d", id, info.getCurrentRepetition(), info.getTotalRepetitions())
            .isTrue();
    }
}