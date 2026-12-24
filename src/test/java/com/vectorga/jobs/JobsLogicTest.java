package com.vectorga.jobs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.Test;

public class JobsLogicTest {
    static final UUID U = UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final ZoneId AR = ZoneId.of("America/Argentina/Buenos_Aires");

    @Test
    public void dayChangesAtSixLocal() {
        long d1 = DailyCycle.dayKey(Instant.parse("2026-12-24T08:59:00Z"), AR, LocalTime.of(6, 0));
        long d2 = DailyCycle.dayKey(Instant.parse("2026-12-24T09:00:00Z"), AR, LocalTime.of(6, 0));
        long d3 = DailyCycle.dayKey(Instant.parse("2026-12-25T08:59:00Z"), AR, LocalTime.of(6, 0));
        assertEquals(d1 + 1, d2);
        assertEquals(d2, d3);
    }

    @Test
    public void rollIsReproducibleAndChangesByDay() {
        assertEquals(JobRoll.roll(1L, U, 100, 3, 6), JobRoll.roll(1L, U, 100, 3, 6));
        assertNotEquals(JobRoll.roll(1L, U, 100, 3, 6), JobRoll.roll(1L, U, 101, 3, 6));
        assertEquals(3, JobRoll.roll(1L, U, 100, 3, 6).size());
    }

    @Test
    public void rollRespectsRangesAndUniqueness() {
        int bonus = 0;
        int total = 0;
        for (long day = 0; day < 500; day++) {
            List<Job> jobs = JobRoll.roll(7L, U, day, 3, 6);
            assertTrue(jobs.stream().filter(j -> j.type() == JobType.RECUPERAR).count() <= 1);
            assertTrue(jobs.stream().filter(j -> j.type() == JobType.LIMPIAR).count() <= 1);
            for (Job j : jobs) {
                int[] r = JobRoll.range(j.type());
                assertTrue(j + "", j.rewardBase() >= r[0] && j.rewardBase() <= r[1]);
                assertEquals(Job.State.OFRECIDO, j.state());
                total++;
                if (j.bonusItem() != null) {
                    bonus++;
                }
            }
        }
        assertTrue("bonus " + bonus + "/" + total, bonus > total * 0.1 && bonus < total * 0.3);
    }

    @Test
    public void destinationSeedSharedByTeam() {
        assertEquals(JobRoll.destinationSeed(1L, "equipoA", 100, JobType.RECUPERAR),
                JobRoll.destinationSeed(1L, "equipoA", 100, JobType.RECUPERAR));
        assertNotEquals(JobRoll.destinationSeed(1L, "equipoA", 100, JobType.RECUPERAR),
                JobRoll.destinationSeed(1L, "equipoB", 100, JobType.RECUPERAR));
    }

    @Test
    public void noCampMeansHunt() {
        Job limpiar = new Job(0, JobType.LIMPIAR, "", 1, 15, null, Job.State.OFRECIDO, 0);
        Job j = JobRoll.withoutCamp(limpiar);
        assertEquals(JobType.CAZAR, j.type());
        assertEquals("saqueadores", j.target());
        assertEquals(5, j.amount());
        int[] r = JobRoll.range(JobType.CAZAR);
        assertTrue(j.rewardBase() >= r[0] && j.rewardBase() <= r[1]);
    }

    @Test
    public void streakAndRewards() {
        assertEquals(2, Streak.next(1, 99, 100));
        assertEquals(1, Streak.next(4, 97, 100));
        assertEquals(3, Streak.next(3, 100, 100));
        assertEquals(0.0, Streak.bonus(1), 1e-9);
        assertEquals(0.1, Streak.bonus(2), 1e-9);
        assertEquals(0.5, Streak.bonus(9), 1e-9);
        assertEquals(15, Rewards.coupons(12, 3));
        assertEquals(12, Rewards.coupons(12, 1));
    }

    @Test
    public void teamShareOnlyNearbyWithTheJob() {
        TeamShare.Member actor = new TeamShare.Member(U, 0, 0);
        TeamShare.Member a = new TeamShare.Member(UUID.randomUUID(), 10, 0);
        TeamShare.Member b = new TeamShare.Member(UUID.randomUUID(), 100, 0);
        TeamShare.Member c = new TeamShare.Member(UUID.randomUUID(), 5, 0);
        List<TeamShare.Member> got = TeamShare.receivers(List.of(actor, a, b, c), actor, 64, m -> m != c);
        assertEquals(List.of(a), got);
    }
}
