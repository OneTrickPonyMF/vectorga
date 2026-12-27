"""Genera el libro de Patchouli de la Guía de supervivencia (contenido en español, carpeta en_us)."""
import json
import pathlib
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"
BOOK_DIR = ROOT / "data/vectorga/patchouli_books/guia"
CONTENT = ROOT / "assets/vectorga/patchouli_books/guia/en_us"

BOOK = {
    "name": "Guía de supervivencia",
    "landing_text": "Lo que hay que saber para durar en la ciudad.$(br2)Elegí un capítulo a la izquierda o usá el "
                    "buscador. La abrís cuando quieras con el botón $(l)Guía$() del inventario.",
    "version": 1,
    "dont_generate_book": True,
    "custom_book_item": "minecraft:written_book",
    "use_resource_pack": True,
    "show_progress": False,
    "show_toasts": False,
    "i18n": False,
    "book_texture": "patchouli:textures/gui/book_brown.png",
    "model": "patchouli:book_brown",
}

CATEGORIES = [
    ("primeros_pasos", "Primeros pasos", "Cómo arrancar, la radio y las teclas.", "minecraft:compass"),
    ("armas", "Armas", "Mesa de armas, planos, munición y pólvora.", "vectorga:piezas_arma"),
    ("chatarra", "Chatarra y desguace", "Materiales, recetas y la mesa de desguace.", "vectorga:chatarra"),
    ("esporas", "Esporas", "Dónde están, máscaras y filtros.", "vectorga:filtro"),
    ("comercio", "Comerciantes y encargos", "Puestos, cupones y trabajos diarios.", "vectorga:cupon"),
]


def text(t, title=None):
    p = {"type": "patchouli:text", "text": t}
    if title:
        p["title"] = title
    return p


def spot(item, t, title=None):
    p = {"type": "patchouli:spotlight", "item": item, "text": t}
    if title:
        p["title"] = title
    return p


def craft(recipe, t=None):
    p = {"type": "patchouli:crafting", "recipe": recipe}
    if t:
        p["text"] = t
    return p


def k(name):
    return f"$(k:{name})"


ENTRIES = {
    "primeros_pasos": [
        ("bienvenida", "El mundo", "minecraft:compass", [
            text("Las ciudades quedaron vacías. Adentro hay $(l)infectados$(), afuera andan $(l)saqueadores$() y, "
                 "repartidos por el mapa, los $(l)puestos$() de FEDRA y de los Luciérnagas, donde se comercia."),
            text("La moneda son los $(item)cupones$(). Salen de los cofres, de los saqueadores y de los encargos de "
                 "los comerciantes.$(br2)Explorá edificios: cocinas, oficinas, botiquines, comisarías y armerías "
                 "tienen botín distinto."),
        ]),
        ("radio", "La radio", "minecraft:compass", [
            text("Al $(l)segundo día$() dentro del juego, la radio te avisa por el chat dónde queda el puesto más "
                 "cercano y lo marca en el mapa como punto de ruta.$(br2)Pasa una sola vez por jugador. Si entrás "
                 "más tarde, los que ya juegan te pueden guiar."),
        ]),
        ("teclas", "Teclas útiles", "minecraft:paper", [
            text(f"Encargos: {k('key.vectorga.encargos')}$(br)Hablar (chat de voz): {k('key.voice_chat')}$(br)"
                 f"Grupos de voz: {k('key.voice_chat_group')}$(br)Poner en la mesa de desguace: "
                 f"{k('key.item_scrapper.place_item')} o click derecho"),
            text(f"Recargar: {k('key.tacz.reload.desc')}$(br)Modo de disparo: {k('key.tacz.fire_select.desc')}$(br)"
                 f"Apuntar: {k('key.tacz.aim.desc')}$(br)Accesorios del arma: {k('key.tacz.refit.desc')}$(br)"
                 f"Revisar el arma: {k('key.tacz.inspect.desc')}$(br)Golpe cuerpo a cuerpo: {k('key.tacz.melee.desc')}"
                 f"$(br)Cambiar de arma: {k('key.taczaddon.switch_gun.desc')}"),
        ]),
        ("notas", "Notas y casetes", "vectorga:nota", [
            spot("vectorga:nota", "Papeles que dejó la gente antes y durante el brote. Salen en los cofres de la "
                 "ciudad, y cada lugar tiene las suyas: la cocina, la farmacia, la comisaría, el hospital.", "Nota"),
            text("Click derecho con la nota en la mano para leerla. Muchas son parte de una historia: abajo dice "
                 "qué parte es y cuántas notas encontraste.$(br2)Se prefiere lo que todavía no leíste, así que "
                 "seguir buscando vale la pena."),
            spot("vectorga:papelito", "Más raros: frases escritas a mano por alguien que conocés.", "Papelito"),
            spot("vectorga:casete", "Muy raros. Click derecho y suena: lo escuchan todos los que están cerca. "
                 "Mientras suena no se puede poner otro.", "Casete"),
        ]),
    ],
    "armas": [
        ("mesa_armas", "La mesa de armas", "tacz:gun_smith_table", [
            spot("tacz:gun_smith_table", "Acá se fabrican armas, munición y accesorios.", "Mesa de armas"),
            text("Armas, munición y accesorios se fabrican en la $(l)mesa de armas$() (Gun Smith Table).$(br2)"
                 "Las recetas piden $(item)chatarra$() en vez de lingotes, y las armas además $(item)piezas de arma"
                 "$(): de 2 a 6, más cuanto más grande es el arma."),
            text("La munición y los accesorios están desde el principio.$(br2)Las $(l)armas$() solo aparecen en la "
                 "mesa cuando aprendiste su plano. Mirá la entrada $(l)Planos$()."),
        ]),
        ("planos", "Planos", "taczblueprints:blueprint_pistol", [
            spot("taczblueprints:blueprint_pistol", "Hay un plano por tipo de arma: pistola, subfusil, escopeta, "
                 "rifle, francotirador, ametralladora y lanzacohetes.", "Plano"),
            text("Cada arma tiene su plano. Lo usás con $(l)click derecho$() en la mano y esa arma queda aprendida "
                 "$(l)solo para vos$().$(br2)Conviene repartirse: cada uno aprende armas distintas y se fabrican "
                 "para el grupo."),
            text("$(l)Dónde conseguirlos:$()$(li)El $(l)armero$() vende 3 planos que cambian en cada reposición y "
                 "son distintos en cada puesto.$(li)Cofres de armerías y comisarías.$(li)A veces, en cualquier "
                 "cofre.$(li)Algunos encargos dan un plano de pistola o subfusil."),
            text("Los precios los ves en el armero. Las pistolas son las más comunes y baratas; las armas pesadas "
                 "son raras y caras."),
        ]),
        ("polvora", "Pólvora", "minecraft:gunpowder", [
            spot("minecraft:gunpowder",
                 "Para fabricar munición.$(li)Cofres de armerías, comisarías y estacionamientos.$(li)El armero "
                 "vende.$(li)Desarmando balas en la mesa de desguace.", "Pólvora"),
        ]),
    ],
    "chatarra": [
        ("materiales", "Materiales", "vectorga:chatarra", [
            spot("vectorga:chatarra", "Metal viejo. Sale de cofres de la ciudad, oficinas y estacionamientos, y de "
                 "desarmar cosas de metal. El comerciante general la compra.", "Chatarra"),
            spot("vectorga:piezas_arma", "Para fabricar armas. Armerías, comisarías, estacionamientos y zonas de "
                 "esporas; también desarmando electrónica o armas. El armero las vende y las compra.",
                 "Piezas de arma"),
            spot("vectorga:tela", "Ropa vieja: cofres de la ciudad, botiquines y desarmando ropa.", "Tela"),
            spot("vectorga:alcohol", "Cocinas y botiquines. El comerciante general lo vende.", "Alcohol"),
            spot("vectorga:cinta", "Cofres de la ciudad. El comerciante general la vende.", "Cinta"),
        ]),
        ("recetas", "Recetas caseras", "vectorga:tela", [
            text("$(l)Venda$(): 2 telas + 1 alcohol en la mesa de crafteo dan 2 vendas.$(br2)$(l)Molotov$(): "
                 "alcohol + tela + botella, en la mesa de armas.$(br)$(l)Daga$(): 3 chatarra + cinta + palo, en la "
                 "mesa de armas."),
            craft("vectorga:filtro", "Filtro para la máscara de gas."),
        ]),
        ("desguace", "La mesa de desguace", "minecraft:anvil", [
            text("Desarma objetos en materiales.$(br2)1. Con el objeto en la mano, $(l)click derecho$() sobre la "
                 "mesa.$(br)2. Con el $(l)martillo$(), $(l)click izquierdo$() sobre la mesa unas veces.$(br)3. Salta "
                 "lo que da."),
            text("$(l)Qué da:$()$(li)Metal (baldes, armaduras, rieles): chatarra.$(li)Electrónica: chatarra y a veces "
                 "piezas.$(li)Ropa: tela.$(li)Balas: pólvora.$(li)Armas: chatarra y piezas según el tamaño, en 3 "
                 "golpes.$(br2)Pasá el mouse por un objeto: si dice $(l)Scrappable$() se puede desarmar."),
            craft("item_scrapper:scrapper_block", "La mesa."),
            craft("item_scrapper:scrapping_hammer", "El martillo."),
        ]),
    ],
    "esporas": [
        ("donde", "Dónde hay esporas", "vectorga:esporas_suelo", [
            spot("vectorga:esporas_suelo", "Si ves estos hongos, estás en zona de esporas.", "Hongos de esporas"),
            text("Las esporas están $(l)bajo tierra$(): sótanos de edificios y túneles y estaciones del subte. Se "
                 "notan por la niebla verde, el moho, la sangre verde y los cuerpos.$(br2)En la calle, arriba de un "
                 "sótano, no pasa nada."),
            text("Sin máscara, tosés unos segundos y después empezás a recibir daño, cada vez más fuerte. Salí y "
                 "se corta.$(br2)Abajo hay $(l)infectados más fuertes$(), pero también mejor botín: los barriles "
                 "de las estaciones pueden tener piezas de arma."),
        ]),
        ("mascaras", "Máscaras y filtros", "vectorga:filtro", [
            text("Solo protegen estas máscaras y cascos; un casco común no sirve. Todas necesitan filtro."),
            spot("survival_instinct:gas_mask_helmet", "", "Máscara de gas"),
            spot("survival_instinct:hazmat_helmet", "", "Máscara hazmat"),
            spot("survival_instinct:fire_fighter_helmet", "", "Máscara de bombero"),
            spot("lrarmor:chemical_protective_helmet", "", "Casco químico"),
            spot("lrarmor:armored_chemical_helmet", "", "Casco químico blindado"),
            spot("vectorga:filtro", "La máscara solo protege con filtro. Cada filtro dura $(l)5 minutos$() dentro de "
                 "las esporas; afuera no se gasta. Una máscara nueva trae uno puesto.", "Filtro"),
            text("Llevá filtros de repuesto en el inventario: cuando se acaba el que tenés puesto, se cambia solo."
                 "$(br2)Pasando el mouse por la máscara ves cuánto filtro le queda. Adentro, arriba de la pantalla, "
                 "se ve el tiempo y los repuestos."),
        ]),
    ],
    "comercio": [
        ("puestos", "Los puestos", "vectorga:cupon", [
            spot("vectorga:cupon", "La moneda de los puestos.", "Cupón"),
            text("En los puestos de FEDRA y de los Luciérnagas hay tres comerciantes: $(l)general$(), "
                 "$(l)médico$() y $(l)armero$(). Click derecho para abrir el comercio.$(br2)Abren a las 6 y cierran a "
                 "las 22 (hora del juego); te avisan una hora antes."),
            text("Cada comerciante compra hasta cierta cantidad y vende lo que le queda en stock. El stock se "
                 "repone cada $(l)3 días$() de juego.$(br2)Alrededor del puesto hay una zona segura."),
        ]),
        ("encargos", "Encargos", "vectorga:paquete", [
            spot("vectorga:paquete", "Lo que buscás en los encargos de Recuperar. Agarralo y volvé a un puesto a cobrar.",
                 "Paquete de suministros"),
            text(f"Cada día tenés encargos nuevos en la pestaña $(l)Encargos$() de cualquier comerciante.$(br2)Los "
                 f"aceptados se ven en un panel con su progreso; lo abrís y cerrás con {k('key.vectorga.encargos')}."),
            text("$(l)Tipos:$()$(li)Conseguir: traer objetos.$(li)Cazar: matar infectados o saqueadores.$(li)"
                 "Recuperar: buscar un paquete en un edificio.$(li)Limpiar: vaciar un campamento de saqueadores."
                 "$(br2)Cumplido, volvé a un puesto a cobrar."),
            text("Algunos traen un extra: munición, botiquín, accesorio o plano de arma.$(br2)Si cumplís encargos "
                 "días seguidos, la racha paga más. Los paquetes de Recuperar que caen en zonas de esporas pagan "
                 "50 % más."),
        ]),
    ],
}


def main():
    if CONTENT.exists():
        shutil.rmtree(CONTENT)
    BOOK_DIR.mkdir(parents=True, exist_ok=True)
    (BOOK_DIR / "book.json").write_text(json.dumps(BOOK, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for i, (cid, name, desc, icon) in enumerate(CATEGORIES):
        d = CONTENT / "categories"
        d.mkdir(parents=True, exist_ok=True)
        (d / f"{cid}.json").write_text(json.dumps({"name": name, "description": desc, "icon": icon, "sortnum": i},
                                                  ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for cid, entries in ENTRIES.items():
        d = CONTENT / "entries" / cid
        d.mkdir(parents=True, exist_ok=True)
        for i, (eid, name, icon, pages) in enumerate(entries):
            e = {"name": name, "icon": icon, "category": f"vectorga:{cid}", "sortnum": i, "pages": pages}
            (d / f"{eid}.json").write_text(json.dumps(e, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
