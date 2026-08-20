package com.example.boxservice.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.boxservice.domain.Box;
import com.example.boxservice.domain.BoxState;
import com.example.boxservice.repository.BoxRepository;
import com.example.boxservice.web.dto.ItemRequest;
import com.example.boxservice.web.dto.LoadItemsRequest;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.open-browser=false")
@SpringBootTest
class ConcurrentLoadTest {
    @Autowired
    private BoxService boxService;

    @Autowired
    private BoxRepository boxRepository;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Test
    @DisplayName("two concurrent loads on an already-LOADING box cannot exceed the limit")
    void concurrentLoadsCannotOverfill() throws Exception {
        String ref = "CONC-" + System.nanoTime() % 1000000L;
        boxRepository.saveAndFlush(new Box(ref, 300, 100, BoxState.LOADING));
        boxService.loadItems(ref, one("Base", 120));

        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        Runnable task = () -> {
            try {
                start.await();
                boxService.loadItems(ref, one("Extra", 100));
                ok.incrementAndGet();
            } catch (Exception e) {
                rejected.incrementAndGet();
            }
        };
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        start.countDown();
        t1.join(TimeUnit.SECONDS.toMillis(20));
        t2.join(TimeUnit.SECONDS.toMillis(20));

        int finalWeight = loadedWeightOf(ref);
        System.out.println(">>> succeeded=" + ok.get() + " rejected=" + rejected.get()
                + " finalWeight=" + finalWeight + "g limit=300g");

        assertThat(finalWeight)
                .as("box must never hold more than its 300g limit")
                .isLessThanOrEqualTo(300);
    }

    int loadedWeightOf(String ref) {
        Number sum = (Number) entityManager.createQuery(
                        "select coalesce(sum(i.weight), 0) from Item i where i.box.txref = :ref")
                .setParameter("ref", ref)
                .getSingleResult();
        return sum.intValue();
    }

    private LoadItemsRequest one(String name, int weight) {
        return new LoadItemsRequest(List.of(new ItemRequest(name, weight, "CODE_1")));
    }
}
