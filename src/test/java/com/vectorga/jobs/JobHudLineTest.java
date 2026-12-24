package com.vectorga.jobs;

import static com.vectorga.jobs.Job.State.ACEPTADO;
import static com.vectorga.jobs.Job.State.CUMPLIDO;
import static com.vectorga.jobs.JobType.CAZAR;
import static com.vectorga.jobs.JobType.CONSEGUIR;
import static com.vectorga.jobs.JobType.RECUPERAR;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class JobHudLineTest {
    static Job job(JobType t, String target, int amount, int progress, Job.State s) {
        return new Job(0, t, target, amount, 6, null, s, progress);
    }

    @Test
    public void huntShowsCount() {
        assertEquals("7/12", JobHudLine.progress(job(CAZAR, "infectados", 12, 7, ACEPTADO), 0, 0));
    }

    @Test
    public void gatherShowsHeldCapped() {
        assertEquals("10/10", JobHudLine.progress(job(CONSEGUIR, "pedido:0", 1, 0, ACEPTADO), 14, 10));
        assertEquals("4/10", JobHudLine.progress(job(CONSEGUIR, "pedido:0", 1, 0, ACEPTADO), 4, 10));
    }

    @Test
    public void destinationHasNoCount() {
        assertNull(JobHudLine.progress(job(RECUPERAR, "10,64,20", 1, 0, ACEPTADO), 0, 0));
    }

    @Test
    public void doneShowsCheck() {
        assertEquals(JobHudLine.DONE, JobHudLine.progress(job(CAZAR, "saqueadores", 5, 5, CUMPLIDO), 0, 0));
    }

    @Test
    public void sporeTargetDetected() {
        assertTrue(JobHudLine.inSpores(job(RECUPERAR, "1,2,3,esporas", 1, 0, ACEPTADO)));
        assertFalse(JobHudLine.inSpores(job(RECUPERAR, "1,2,3", 1, 0, ACEPTADO)));
    }

    @Test
    public void labelKeys() {
        assertEquals("vectorga.hud.cazar_infectados", JobHudLine.labelKey(job(CAZAR, "infectados", 8, 0, ACEPTADO)));
        assertEquals("vectorga.hud.recuperar_esporas",
                JobHudLine.labelKey(job(RECUPERAR, "1,2,3,esporas", 1, 0, ACEPTADO)));
        assertEquals("vectorga.hud.recuperar", JobHudLine.labelKey(job(RECUPERAR, "1,2,3", 1, 0, ACEPTADO)));
        assertEquals("vectorga.hud.conseguir", JobHudLine.labelKey(job(CONSEGUIR, "pedido:0", 10, 0, ACEPTADO)));
        assertEquals("vectorga.hud.limpiar", JobHudLine.labelKey(job(JobType.LIMPIAR, "", 1, 0, ACEPTADO)));
    }

    @Test
    public void withRewardKeepsRest() {
        Job j = job(CAZAR, "infectados", 8, 3, ACEPTADO).withReward(9);
        assertEquals(9, j.rewardBase());
        assertEquals(3, j.progress());
        assertEquals(ACEPTADO, j.state());
    }
}
