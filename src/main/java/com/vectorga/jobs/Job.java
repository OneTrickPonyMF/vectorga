package com.vectorga.jobs;

/**
 * Un encargo del día. {@code target}: en Conseguir "pedido:N" (índice en encargos/conseguir.json); en Cazar
 * "infectados" o "saqueadores"; en Recuperar y Limpiar la posición "x,y,z" (vacía hasta que se acepta).
 * {@code bonusItem}: null, "municion", "botiquin" o "accesorio".
 */
public record Job(int slot, JobType type, String target, int amount, int rewardBase, String bonusItem, State state,
                  int progress) {
    public enum State { OFRECIDO, ACEPTADO, CUMPLIDO, COBRADO }

    public Job withState(State s) {
        return new Job(slot, type, target, amount, rewardBase, bonusItem, s, progress);
    }

    public Job withTarget(String t) {
        return new Job(slot, type, t, amount, rewardBase, bonusItem, state, progress);
    }

    public Job withReward(int reward) {
        return new Job(slot, type, target, amount, reward, bonusItem, state, progress);
    }

    /** Suma avance; si llega a {@code amount} pasa a CUMPLIDO. Solo cuenta si está ACEPTADO. */
    public Job advance(int n) {
        if (state != State.ACEPTADO) {
            return this;
        }
        int p = Math.min(amount, progress + n);
        return new Job(slot, type, target, amount, rewardBase, bonusItem, p >= amount ? State.CUMPLIDO : state, p);
    }
}
