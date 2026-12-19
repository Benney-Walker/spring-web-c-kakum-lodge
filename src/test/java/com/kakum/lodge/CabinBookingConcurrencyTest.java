package com.kakum.lodge;

import com.kakum.lodge.dto.BookingOutcome;
import com.kakum.lodge.dto.CabinBookingRequest;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.service.CabinBookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

// A slow network makes a guest's app retry while the first request is still running.
// These requests really race against the database, so the cabin row lock is what is tested.
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class CabinBookingConcurrencyTest {

    private static final int CONCURRENT_CLIENTS = 8;
    private static final int POOL_SHUTDOWN_SECONDS = 10;
    private static final long FOREST_FAMILY = 3L;
    private static final CabinBookingRequest REQUEST = new CabinBookingRequest(FOREST_FAMILY,
            LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 11), 4, "Nana Asante", "0277001122");

    @Autowired
    private CabinBookingService service;

    @Autowired
    private BookingRepository bookings;

    @Test
    void theSameRequestSentAtOnceCreatesOneBooking() throws Exception {
        List<BookingOutcome> outcomes = runConcurrently(() -> service.book("same-key", REQUEST));

        long created = outcomes.stream().filter(outcome -> !outcome.replayed()).count();
        long distinctIds = outcomes.stream().map(outcome -> outcome.booking().id())
                .distinct().count();
        assertEquals(1, created);
        assertEquals(1, distinctIds);
        assertEquals(1, bookings.findByCabinIdOrderByIdAsc(FOREST_FAMILY).size());
    }

    @Test
    void differentKeysForTheSameDatesAtOnceLetOnlyOneThrough() throws Exception {
        AtomicInteger keyNumber = new AtomicInteger();

        List<String> results =
                runConcurrently(() -> tryBooking("key-" + keyNumber.incrementAndGet()));

        assertEquals(1, results.stream().filter("created"::equals).count());
        assertEquals(CONCURRENT_CLIENTS - 1, results.stream().filter("conflict"::equals).count());
        assertEquals(1, bookings.findByCabinIdOrderByIdAsc(FOREST_FAMILY).size());
    }

    private String tryBooking(String key) {
        try {
            service.book(key, REQUEST);
            return "created";
        } catch (BookingConflictException conflict) {
            return "conflict";
        }
    }

    // Starts every client at the same moment, so the requests truly race.
    private <T> List<T> runConcurrently(Callable<T> client)
            throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_CLIENTS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        for (int i = 0; i < CONCURRENT_CLIENTS; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                return client.call();
            }));
        }
        start.countDown();
        List<T> results = new ArrayList<>();
        for (Future<T> future : futures) {
            results.add(future.get());
        }
        pool.shutdown();
        pool.awaitTermination(POOL_SHUTDOWN_SECONDS, TimeUnit.SECONDS);
        return results;
    }
}
