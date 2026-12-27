package com.vectorga;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configuración común: vectorga-common.toml. */
public final class VectorgaConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue BARREL_CHANCE;
    public static final ForgeConfigSpec.IntValue BARREL_MAX;
    public static final ForgeConfigSpec.IntValue COUPON_DROP_MIN;
    public static final ForgeConfigSpec.IntValue COUPON_DROP_MAX;
    public static final ForgeConfigSpec.BooleanValue FURNISH_ON;
    public static final ForgeConfigSpec.DoubleValue FURNISH_CHANCE;
    public static final ForgeConfigSpec.IntValue FURNITURE_MAX;
    public static final ForgeConfigSpec.IntValue DECAY_MAX;
    public static final ForgeConfigSpec.DoubleValue BARRICADE_CHANCE;
    public static final ForgeConfigSpec.BooleanValue OUTPOST_WORLDGEN;
    public static final ForgeConfigSpec.IntValue OUTPOST_DISTANCE;
    public static final ForgeConfigSpec.IntValue SAFE_RADIUS;
    public static final ForgeConfigSpec.IntValue OPEN_HOUR;
    public static final ForgeConfigSpec.IntValue CLOSE_HOUR;
    public static final ForgeConfigSpec.IntValue WARN_HOURS;
    public static final ForgeConfigSpec.IntValue RESTOCK_DAYS;
    public static final ForgeConfigSpec.ConfigValue<String> JOBS_RENEW_AT;
    public static final ForgeConfigSpec.ConfigValue<String> JOBS_ZONE;
    public static final ForgeConfigSpec.IntValue JOBS_PER_DAY;
    public static final ForgeConfigSpec.IntValue JOBS_TEAM_DISTANCE;
    public static final ForgeConfigSpec.BooleanValue SPORES_ON;
    public static final ForgeConfigSpec.DoubleValue SPORE_CELLAR;
    public static final ForgeConfigSpec.DoubleValue SPORE_TUNNEL;
    public static final ForgeConfigSpec.DoubleValue SPORE_STATION;
    public static final ForgeConfigSpec.IntValue SPORE_FILTER;
    public static final ForgeConfigSpec.IntValue SPORE_WARN;
    public static final ForgeConfigSpec.DoubleValue SPORE_DAMAGE_START;
    public static final ForgeConfigSpec.DoubleValue SPORE_DAMAGE_MAX;
    public static final ForgeConfigSpec.BooleanValue MUTANTS_ON;
    public static final ForgeConfigSpec.IntValue MUTANTS_CAP;
    public static final ForgeConfigSpec.DoubleValue SPORE_RECOVER;
    public static final ForgeConfigSpec.BooleanValue SIEGE_ON;
    public static final ForgeConfigSpec.IntValue SIEGE_EVERY_DAYS;
    public static final ForgeConfigSpec.IntValue SIEGE_HOUR;
    public static final ForgeConfigSpec.IntValue SIEGE_MIN_PLAYERS;
    public static final ForgeConfigSpec.IntValue SIEGE_MINUTES;
    public static final ForgeConfigSpec.IntValue SIEGE_REWARD;
    public static final ForgeConfigSpec.IntValue SIEGE_REACH;
    public static final ForgeConfigSpec.DoubleValue NOTE_CHANCE;
    public static final ForgeConfigSpec.DoubleValue PAPELITO_CHANCE;
    public static final ForgeConfigSpec.DoubleValue TAPE_CHANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Loot de ciudades y cupones").push("loot");
        BARREL_CHANCE = b.comment("Chance de que un piso de un edificio de Lost Cities reciba barriles extra (0 a 1)")
                .defineInRange("barrilesChance", 0.35, 0.0, 1.0);
        BARREL_MAX = b.comment("Máximo de barriles extra por piso")
                .defineInRange("barrilesMax", 2, 0, 4);
        COUPON_DROP_MIN = b.comment("Cupones mínimos que suelta un saqueador al morir")
                .defineInRange("cuponesSaqueadorMin", 0, 0, 64);
        COUPON_DROP_MAX = b.comment("Cupones máximos que suelta un saqueador al morir")
                .defineInRange("cuponesSaqueadorMax", 3, 0, 64);
        b.pop();
        b.comment("Amueblado de los edificios de Lost Cities (Refurbished Furniture y Horror Element)").push("amueblado");
        FURNISH_ON = b.comment("Amueblar los pisos de los edificios nuevos").define("activado", true);
        FURNISH_CHANCE = b.comment("Chance de amueblar cada piso (0 a 1)").defineInRange("chancePiso", 0.8, 0.0, 1.0);
        FURNITURE_MAX = b.comment("Máximo de muebles por piso (se ponen de 3 a este número)").defineInRange("maxMuebles", 6, 0, 12);
        DECAY_MAX = b.comment("Máximo de decoraciones de abandono por piso").defineInRange("maxAbandono", 3, 0, 8);
        BARRICADE_CHANCE = b.comment("Chance de tapar con barricada cada ventana de planta baja y primer piso")
                .defineInRange("chanceBarricada", 0.15, 0.0, 1.0);
        b.pop();
        b.comment("Puestos de comercio").push("puestos");
        OUTPOST_WORLDGEN = b.comment("Generar puestos con el mundo (fuera de las ciudades)").define("generarConMundo", true);
        OUTPOST_DISTANCE = b.comment("Distancia aproximada entre puestos generados, en bloques")
                .defineInRange("distancia", 1000, 300, 10000);
        SAFE_RADIUS = b.comment("Radio de la zona segura alrededor del centro del puesto, en bloques")
                .defineInRange("radioZonaSegura", 24, 8, 64);
        OPEN_HOUR = b.comment("Hora del juego en que abre (0 a 23)").defineInRange("horaApertura", 6, 0, 23);
        CLOSE_HOUR = b.comment("Hora del juego en que cierra (1 a 24)").defineInRange("horaCierre", 22, 1, 24);
        WARN_HOURS = b.comment("Horas de juego antes del cierre en que se avisa").defineInRange("avisoCierreHoras", 1, 0, 6);
        RESTOCK_DAYS = b.comment("Cada cuántos días de juego se repone el stock").defineInRange("reposicionDias", 3, 1, 30);
        b.pop();
        b.comment("Encargos diarios (se renuevan cada día real)").push("encargos");
        JOBS_RENEW_AT = b.comment("Hora local de renovación (HH:MM)").define("horaRenovacion", "06:00");
        JOBS_ZONE = b.comment("Zona horaria de la renovación").define("zonaHoraria", "America/Argentina/Buenos_Aires");
        JOBS_PER_DAY = b.comment("Encargos por jugador por día").defineInRange("porDia", 3, 1, 6);
        JOBS_TEAM_DISTANCE = b.comment("Distancia a la que el avance cuenta para los compañeros de equipo")
                .defineInRange("distanciaEquipo", 64, 0, 512);
        b.pop();
        b.comment("Zonas de esporas bajo tierra (sótanos y túneles de subte de Lost Cities)").push("esporas");
        SPORES_ON = b.comment("Generar zonas de esporas en los chunks nuevos").define("activado", true);
        SPORE_CELLAR = b.comment("Chance de que el sótano de un edificio tenga esporas (0 a 1)")
                .defineInRange("chanceSotano", 0.25, 0.0, 1.0);
        SPORE_TUNNEL = b.comment("Chance de que los túneles de una región de 8x8 chunks tengan esporas (0 a 1)")
                .defineInRange("chanceTunel", 0.30, 0.0, 1.0);
        SPORE_STATION = b.comment("Chance de que una estación subterránea tenga esporas (0 a 1)")
                .defineInRange("chanceEstacion", 0.40, 0.0, 1.0);
        SPORE_FILTER = b.comment("Segundos que dura un filtro dentro de las esporas")
                .defineInRange("duracionFiltroSegundos", 300, 10, 3600);
        SPORE_WARN = b.comment("Segundos de aviso (tos, velo) antes del primer daño sin máscara")
                .defineInRange("segundosAviso", 5, 0, 60);
        SPORE_DAMAGE_START = b.comment("Daño del primer golpe de esporas (2 = un corazón); sube 1 cada 10 segundos")
                .defineInRange("danioInicial", 2.0, 0.0, 20.0);
        SPORE_DAMAGE_MAX = b.comment("Daño máximo por golpe de esporas").defineInRange("danioMaximo", 6.0, 0.0, 40.0);
        MUTANTS_ON = b.comment("Hacer aparecer infectados (data/vectorga/esporas/criaturas.json) dentro de las zonas")
                .define("mutantes", true);
        MUTANTS_CAP = b.comment("Máximo de infectados dentro de las esporas a 32 bloques de cada jugador")
                .defineInRange("topeMutantes", 6, 0, 32);
        SPORE_RECOVER = b.comment("Chance de que el paquete de un encargo Recuperar vaya a una zona de esporas (paga 50 % más)")
                .defineInRange("chanceRecuperarEnEsporas", 0.30, 0.0, 1.0);
        b.pop();
        b.push("asedio");
        SIEGE_ON = b.comment("Ataques de infectados a los puestos").define("activado", true);
        SIEGE_EVERY_DAYS = b.comment("Días de juego mínimos entre un ataque y el siguiente")
                .defineInRange("cadaDias", 4, 1, 60);
        SIEGE_HOUR = b.comment("Hora del juego en que puede empezar un ataque").defineInRange("hora", 15, 0, 23);
        SIEGE_MIN_PLAYERS = b.comment("Jugadores conectados necesarios para que haya ataque")
                .defineInRange("minJugadores", 2, 1, 50);
        SIEGE_MINUTES = b.comment("Minutos para matar las 3 olas").defineInRange("minutos", 8, 2, 30);
        SIEGE_REWARD = b.comment("Cupones para cada jugador que ayudó a defender").defineInRange("recompensa", 6, 0, 64);
        SIEGE_REACH = b.comment("Solo se ataca un puesto a esta distancia (bloques) de algún jugador")
                .defineInRange("distanciaMaxima", 1500, 100, 10000);
        b.pop();
        b.push("notas");
        NOTE_CHANCE = b.comment("Chance de que un cofre de la ciudad traiga una nota (data/vectorga/notas)")
                .defineInRange("probNota", 0.30, 0.0, 1.0);
        PAPELITO_CHANCE = b.comment("Chance de que un cofre de la ciudad traiga un papelito con una frase del grupo")
                .defineInRange("probPapelito", 0.08, 0.0, 1.0);
        TAPE_CHANCE = b.comment("Chance de que un cofre de la ciudad traiga un casete (data/vectorga/casetes)")
                .defineInRange("probCasete", 0.01, 0.0, 1.0);
        b.pop();
        SPEC = b.build();
    }

    private VectorgaConfig() {
    }
}
