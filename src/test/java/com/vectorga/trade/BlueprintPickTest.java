package com.vectorga.trade;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class BlueprintPickTest {
    static final Map<String, BlueprintPick.Rule> RULES = Map.of("pistol", new BlueprintPick.Rule(8, 100),
            "rifle", new BlueprintPick.Rule(18, 50), "rpg", new BlueprintPick.Rule(35, 0),
            "default", new BlueprintPick.Rule(15, 20));

    static List<BlueprintPick.Candidate> guns() {
        List<BlueprintPick.Candidate> l = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            l.add(new BlueprintPick.Candidate("tacz:gun/p" + i, "pistol"));
            l.add(new BlueprintPick.Candidate("tacz:gun/r" + i, "rifle"));
        }
        l.add(new BlueprintPick.Candidate("tacz:gun/rocket", "rpg"));
        l.add(new BlueprintPick.Candidate("tacz:gun/raro", "laser"));
        return l;
    }

    @Test
    public void picksDistinctAndDeterministic() {
        List<BlueprintPick.Candidate> a = BlueprintPick.pick(guns(), RULES, 3, 42L);
        assertEquals(3, a.size());
        assertEquals(3, new HashSet<>(a).size());
        assertEquals(a, BlueprintPick.pick(guns(), RULES, 3, 42L));
    }

    @Test
    public void zeroWeightNeverPicked() {
        for (long s = 0; s < 300; s++) {
            for (BlueprintPick.Candidate c : BlueprintPick.pick(guns(), RULES, 3, s)) {
                assertTrue(!c.type().equals("rpg"));
            }
        }
    }

    @Test
    public void pistolsMoreCommonThanRifles() {
        int p = 0;
        int r = 0;
        for (long s = 0; s < 2000; s++) {
            for (BlueprintPick.Candidate c : BlueprintPick.pick(guns(), RULES, 1, s)) {
                p += c.type().equals("pistol") ? 1 : 0;
                r += c.type().equals("rifle") ? 1 : 0;
            }
        }
        assertTrue("pistolas " + p + " rifles " + r, p > r * 1.5);
    }

    @Test
    public void unknownTypeUsesDefault() {
        assertEquals(15, BlueprintPick.rule(RULES, "laser").price());
        assertEquals("taczblueprints:blueprint_default", BlueprintPick.itemFor("laser"));
        assertEquals("taczblueprints:blueprint_pistol", BlueprintPick.itemFor("pistol"));
        assertEquals("{GunId:\"tacz:gun/glock_17\"}", BlueprintPick.nbt("tacz:gun/glock_17"));
    }

    @Test
    public void fewerCandidatesThanWanted() {
        assertEquals(1, BlueprintPick.pick(List.of(new BlueprintPick.Candidate("a:gun/x", "pistol")), RULES, 3, 1L).size());
    }
}
