"""
Dixième série : mobilier et objets de vie (cahier des charges « mobilier, objets de vie et décoration contextuelle »).
  Civil (villes) : consoles, téléviseurs, poste de jeu, audio, montres et bijoux, objets du quotidien, canapés d'angle, cuisine,
  salle de bain, plantes et décoration. Les petits objets portent leur propre meuble : ils se posent directement au sol.
  Militaire (bases) : casiers ouverts et fermés (US et URSS), table de chambrée, paquetage, fanions, lavabos, bureau d'officier.
Modèles originaux, sans marque. La face visible est au nord. Importé par generate_realism_decor.py.
"""


def stand(top=8, col="dwood", leg="black", x0=1, x1=15, z0=3, z1=13):
    """Petit meuble d'appoint : plateau et quatre pieds."""
    out = [(x0, top - 2, z0, x1, top, z1, col)]
    for x in (x0, x1 - 1.6):
        for z in (z0, z1 - 1.6):
            out.append((x, 0, z, x + 1.6, top - 2, z + 1.6, leg))
    return out


def pad(x, y, z, col):
    """Manette : corps, poignées et deux sticks."""
    return [(x, y, z, x + 4, y + 1, z + 2.4, col), (x - 0.4, y, z - 1, x + 1, y + 0.8, z, col), (x + 3, y, z - 1, x + 4.4, y + 0.8, z, col),
            (x + 0.8, y + 1, z + 0.8, x + 1.4, y + 1.4, z + 1.4, "carbon"), (x + 2.6, y + 1, z + 0.8, x + 3.2, y + 1.4, z + 1.4, "carbon")]


def wall_tv(face):
    """Écran mural de deux blocs de large, plaqué au mur du fond."""
    screen = (-7, 2.6, 14.6, 23, 15.4, 15, "black", {"north": "anim"}) if face else (-7, 2.6, 14.6, 23, 15.4, 15, "obsidian")
    out = [(-8, 2, 15, 24, 16, 16, "carbon"), screen, (6, 1.2, 15, 10, 2, 15.6, "steel")]
    if not face:
        out.append((-4, 10, 14.5, 2, 12, 14.6, "slate"))
    return out


def corner_sofa(col, cushion_a, cushion_b):
    return [(0, 0, 2, 16, 6, 16, col), (0, 6, 12, 16, 14, 16, col), (0, 6, 2, 4, 14, 12, col), (4.2, 6, 3, 9.8, 7.4, 12, col),
            (10.2, 6, 3, 15.8, 7.4, 12, col), (5, 7.4, 9.6, 9, 12, 11.8, cushion_a), (10.6, 7.4, 9.6, 14.4, 11.4, 11.8, cushion_b),
            (4.2, 7.4, 4, 5.8, 11, 8, cushion_b), (1, -0.01, 3, 2, 0.6, 4, "black")]


def rug(a, b, c):
    return [(0, 0, 0, 16, 0.4, 16, a), (2, 0.4, 2, 14, 0.5, 14, b), (4, 0.5, 4, 12, 0.6, 12, a), (6, 0.6, 6, 10, 0.7, 10, c),
            (1, 0.4, 7, 2, 0.5, 9, c), (14, 0.4, 7, 15, 0.5, 9, c)]


def mil_locker(body, door, opened, mark):
    """Armoire métallique réglementaire : fentes d'aération, porte-nom, cadenas ; variante ouverte avec paquetage."""
    out = [(1, 0, 6, 2, 30, 15, body), (14, 0, 6, 15, 30, 15, body), (1, 0, 14, 15, 30, 15, body), (1, 29, 6, 15, 30, 15, body), (1, 0, 6, 15, 1, 15, body)]
    if opened:
        out += [(2, 20, 7, 14, 20.6, 14, "steel"), (2, 10, 7, 14, 10.6, 14, "steel"),
                (4, 20.6, 8, 11, 23, 13, mark), (3.4, 20.6, 7.6, 11.6, 21.4, 13.4, mark),          # casque
                (3, 10.6, 9, 13, 13, 13, "camo_g"), (3.4, 13, 9, 12.6, 14.4, 13, "khaki"),          # uniforme plié
                (4, 12, 8, 12, 19, 9, "carbon"),                                                    # gilet pare-balles
                (3, 1, 8, 7, 5, 13, "black"), (9, 1, 8, 13, 5, 13, "black"), (3, 1, 7, 7, 2.4, 8, "black"), (9, 1, 7, 13, 2.4, 8, "black"),
                (11, 22, 9, 13, 25, 11, "cardboard"), (1, 1, 1, 2, 29, 6.8, door)]                  # porte ouverte
    else:
        out += [(2, 1, 6, 14, 29, 7, door), (7.8, 1, 5.8, 8.2, 29, 6, body)]
        for y in (22.5, 23.8, 25.1, 3.5, 4.8):
            out += [(3.4, y, 5.7, 6.8, y + 0.6, 6, "black"), (9.2, y, 5.7, 12.6, y + 0.6, 6, "black")]
        out += [(4, 19, 5.6, 7, 20.4, 6, "paper"), (10, 19, 5.6, 13, 20.4, 6, "paper"), (6.4, 14, 5, 7.4, 16.4, 6, "chrome"), (8.6, 14, 5, 9.6, 15.6, 6, "brass")]
    return out


def pennant(cloth, emblem):
    return [(1, 14, 15, 15, 15, 15.6, "brass"), (2, 6, 15.4, 14, 14, 16, cloth), (4, 3.6, 15.4, 12, 6, 16, cloth), (6, 2, 15.4, 10, 3.6, 16, cloth),
            (6.6, 8, 15, 9.4, 13, 15.4, emblem), (5, 9.6, 15, 11, 11.4, 15.4, emblem), (2, 6, 15.2, 14, 6.8, 15.4, "gold")]


def civil(id, fr, en, elements, **kw):
    return dict(id=id, fr=fr, en=en, elements=elements, **kw)


DECOS10 = [
    # ================================================== HIGH-TECH ET DIVERTISSEMENT (villes uniquement)
    civil("console_white", "Console de jeu blanche à ailettes", "White finned game console", stand(7) + [
        (4, 7, 6, 4.8, 17, 11, "white"), (4.8, 7, 6.6, 7.2, 16, 10.4, "carbon"), (7.2, 7, 6, 8, 17, 11, "white"), (4.8, 8, 6.3, 5.2, 14, 6.6, "neon_blue")] + pad(9.4, 7, 6, "white"), light=4),
    civil("console_tower_black", "Console de jeu tour noire", "Black tower game console", stand(7) + [
        (3, 7, 6, 8, 16, 11, "carbon"), (3.6, 16, 6.6, 7.4, 16.3, 10.4, "green"), (4.4, 16.3, 7.4, 6.6, 16.5, 9.6, "carbon"), (3.6, 13, 5.8, 4.4, 14, 6, "chrome")] + pad(9.4, 7, 6, "carbon")),
    civil("console_dock", "Console portable sur son socle", "Docked handheld console", stand(7) + [
        (3, 7, 7, 13, 10, 10, "carbon"), (4.6, 9, 7.8, 11.4, 14.6, 9, "black"), (5, 9.6, 7.6, 11, 14, 7.8, "cyan"), (3, 9, 7.8, 4.6, 14.6, 9, "red"),
        (11.4, 9, 7.8, 13, 14.6, 9, "blue"), (3.4, 12.6, 7.4, 4.2, 13.4, 7.8, "black"), (11.8, 10.4, 7.4, 12.6, 11.2, 7.8, "black")], light=4),
    civil("wall_tv_off", "Téléviseur mural éteint", "Wall TV (off)", wall_tv(False), passable=True),
    civil("wall_tv_news", "Téléviseur mural (informations)", "Wall TV (news)", wall_tv(True), passable=True, anim="tv", light=9),
    civil("wall_tv_game", "Téléviseur mural (jeu vidéo)", "Wall TV (video game)", wall_tv(True), passable=True, anim="arcade", light=9),
    civil("tv_stand_soundbar", "Meuble TV et barre de son", "TV stand with soundbar", [
        (0, 1, 6, 16, 9, 16, "dwood"), (0, 0, 7, 1.6, 1, 8.6, "black"), (14.4, 0, 7, 16, 1, 8.6, "black"), (1, 3, 5.6, 7.6, 7, 6, "offwhite"), (8.4, 3, 5.6, 15, 7, 6, "offwhite"),
        (2, 9, 8, 14, 11, 11, "carbon"), (3, 9.6, 7.8, 13, 10.4, 8, "slate"), (0, 8, 15.6, 16, 9, 16, "neon_blue")], light=9),
    civil("gaming_pc_desk", "Poste de jeu : deux écrans et tour vitrée", "Gaming PC desk", [
        (0, 10, 4, 16, 11.4, 16, "carbon"), (0, 0, 14, 1.4, 10, 16, "carbon"), (14.6, 0, 14, 16, 10, 16, "carbon"), (0, 0, 4, 1.4, 10, 5.4, "carbon"), (14.6, 0, 4, 16, 10, 5.4, "carbon"),
        (0.4, 13, 12.6, 7.6, 19, 13.6, "black", {"north": "anim"}), (8.4, 13, 12.6, 15.6, 19, 13.6, "black", {"north": "anim"}), (3.4, 11.4, 13, 4.6, 13, 14, "steel"), (11.4, 11.4, 13, 12.6, 13, 14, "steel"),
        (1, 11.4, 5, 12, 11.6, 11, "slate"), (2, 11.6, 6, 9, 12.2, 9, "black"), (2.4, 12.2, 6.4, 4.4, 12.3, 8.6, "neon_pink"), (4.4, 12.2, 6.4, 6.6, 12.3, 8.6, "neon_blue"), (6.6, 12.2, 6.4, 8.6, 12.3, 8.6, "mint"),
        (10, 11.6, 7, 11.4, 12.4, 9, "white"), (13, 11.4, 8, 15.6, 18, 13, "glass"), (13.4, 12.4, 8.2, 15, 14, 8.6, "neon_blue"), (13.4, 14.8, 8.2, 15, 16.4, 8.6, "neon_pink")], anim="desktop", light=9),
    civil("gaming_chair", "Fauteuil de jeu", "Gaming chair", [
        (4, 0, 7, 12, 1, 9, "black"), (7, 0, 4, 9, 1, 12, "black"), (7.2, 1, 7.2, 8.8, 6, 8.8, "steel"), (3, 6, 3, 13, 8.4, 13, "carbon"), (3.6, 8.4, 11, 12.4, 22, 13.4, "carbon"),
        (5, 9, 10.8, 6.4, 21, 11, "red"), (9.6, 9, 10.8, 11, 21, 11, "red"), (5, 18, 10.4, 11, 21, 11, "black"), (2, 8.4, 5, 3.6, 11, 11, "black"), (12.4, 8.4, 5, 14, 11, 11, "black")]),
    civil("bluetooth_speaker", "Enceinte sans fil", "Wireless speaker", stand(8, "plank_dark") + [
        (5.4, 8, 5.4, 10.6, 16, 10.6, "carbon"), (5, 9, 6, 11, 15, 10, "slate"), (6, 9, 5, 10, 15, 11, "slate"), (6, 16, 6, 10, 16.6, 10, "black"), (7.4, 16.6, 7.4, 8.6, 16.8, 8.6, "neon_blue")], light=3),
    civil("vinyl_player", "Platine vinyle et pochettes", "Record player", stand(9) + [
        (2, 9, 4, 11, 10.6, 12, "wood"), (3, 10.6, 5, 9, 11, 11, "black"), (5.4, 11, 7.4, 6.6, 11.2, 8.6, "red"), (9.4, 10.6, 5, 10, 11.6, 9, "steel"),
        (12, 9, 5, 13, 15, 11, "usa_red"), (13.2, 9, 5, 14, 14.4, 11, "mustard"), (2, 2, 5, 14, 6, 11, "cardboard")]),
    civil("headphone_stand", "Casque sur son support", "Headphone stand", stand(9, "offwhite") + [
        (6, 9, 6, 10, 10, 10, "black"), (7.4, 10, 7.4, 8.6, 17, 8.6, "steel"), (4, 17, 7, 12, 18, 9, "carbon"), (3.6, 12, 6, 5.6, 17, 10, "carbon"), (10.4, 12, 6, 12.4, 17, 10, "carbon"),
        (5.6, 13, 6.6, 6, 16, 9.4, "red"), (10, 13, 6.6, 10.4, 16, 9.4, "red")]),
    civil("vr_headset", "Casque de réalité virtuelle", "VR headset", stand(9) + [
        (4, 9, 6, 12, 13, 10, "white"), (4.4, 9.6, 5.4, 11.6, 12.4, 6, "black"), (3, 10, 7, 4, 12, 13, "carbon"), (12, 10, 7, 13, 12, 13, "carbon"), (3, 10, 12.4, 13, 12, 13.4, "carbon"),
        (1.6, 9, 4, 3.4, 10.4, 7, "white"), (12.6, 9, 4, 14.4, 10.4, 7, "white")]),
    # ================================================== LUXE ET OBJETS DU QUOTIDIEN
    civil("luxury_watch_case", "Montre de luxe dans son écrin", "Luxury watch in its case", stand(10) + [
        (4, 10, 5, 12, 11.4, 11, "wine"), (4, 11.4, 10.2, 12, 16, 11, "wine"), (4.6, 12, 10, 11.4, 15.4, 10.2, "cream"), (5.6, 11.4, 6, 10.4, 12, 10, "cream"),
        (7, 12, 5.6, 9, 12.4, 10.4, "steel"), (6.4, 12, 6.6, 9.6, 13, 9.4, "gold"), (7, 13, 7.2, 9, 13.2, 8.8, "usa_blue")]),
    civil("smart_watch_dock", "Montre connectée sur son chargeur", "Smartwatch on charger", stand(10, "offwhite") + [
        (5.6, 10, 6, 10.4, 10.8, 10, "chrome"), (7, 10.8, 8, 9, 13, 9.4, "steel"), (6, 13, 6.6, 10, 16.4, 8.4, "black"), (6.6, 13.6, 6.4, 9.4, 15.8, 6.6, "cyan"), (7, 16.4, 7, 9, 17.6, 8, "slate")], light=3),
    civil("jewelry_box", "Coiffeuse et boîte à bijoux", "Dressing table with jewelry", stand(11, "cream", "brass") + [
        (3, 11, 11, 13, 22, 12, "brass"), (4, 12, 10.8, 12, 21, 11, "ice"), (2.6, 11, 4, 8.4, 12.6, 9, "wine"), (3.4, 12.6, 5, 4.4, 13.2, 6, "gold"), (5, 12.6, 5.6, 6, 13.4, 6.6, "chrome"),
        (6.4, 12.6, 7, 7.4, 13.2, 8, "gold"), (10, 11, 5, 13, 11.6, 8, "crystal"), (10.6, 11.6, 5.6, 11.4, 12.2, 6.4, "gold"), (11.8, 11.6, 6.6, 12.6, 12.4, 7.4, "emerald")]),
    civil("necklace_bust", "Colliers sur buste de présentation", "Necklaces on display bust", stand(9) + [
        (6, 9, 6, 10, 10, 10, "black"), (7.2, 10, 7.2, 8.8, 13, 8.8, "black"), (5, 13, 6.4, 11, 18, 9.6, "carbon"), (6.6, 18, 6.8, 9.4, 21, 9.2, "carbon"),
        (6, 17, 6.2, 6.6, 18, 6.4, "gold"), (6.6, 16, 6.2, 9.4, 16.8, 6.4, "gold"), (9.4, 17, 6.2, 10, 18, 6.4, "gold"), (7.4, 15, 6, 8.6, 16, 6.4, "emerald"),
        (5.6, 15, 6.2, 6.2, 16, 6.4, "chrome"), (9.8, 15, 6.2, 10.4, 16, 6.4, "chrome"), (6.2, 14, 6.2, 9.8, 14.6, 6.4, "chrome")]),
    civil("sunglasses_tray", "Lunettes et vide-poche", "Glasses on a tray", stand(9, "wood") + [
        (3, 9, 5, 13, 9.6, 11, "leather"), (4, 9.6, 6, 7, 10.6, 8.4, "black"), (8.6, 9.6, 6, 11.6, 10.6, 8.4, "black"), (7, 10, 6.6, 8.6, 10.4, 7, "gold"),
        (3.6, 10, 8.4, 4.2, 10.4, 10.6, "gold"), (11.4, 10, 8.4, 12, 10.4, 10.6, "gold")]),
    civil("smartphone_charging", "Téléphone en charge", "Charging smartphone", stand(9, "offwhite") + [
        (6, 9, 5, 10, 9.6, 12, "carbon"), (6.3, 9.6, 5.4, 9.7, 9.7, 11.6, "cyan"), (7.7, 9.2, 12, 8.3, 9.6, 14, "white"), (11, 9, 9, 13, 10.6, 11, "white")], light=2),
    civil("keys_wallet", "Console d'entrée : clés et portefeuille", "Keys and wallet on a console", stand(11, "plank_dark", "black", 1, 15, 8, 15) + [
        (3, 11, 9, 8, 12.4, 13, "leather"), (3.4, 12.4, 9.4, 7.6, 12.6, 12.6, "brown"), (10, 11, 10, 12, 11.4, 12, "steel"), (12, 11, 10.6, 14, 11.3, 11.2, "brass"),
        (10.6, 11, 12, 11.2, 11.3, 14, "brass"), (9, 11, 9, 10, 11.8, 10, "red"), (1, 2, 9, 15, 3, 14, "wood"), (3, 3, 9, 6, 5, 13, "black"), (9, 3, 9, 12, 5, 13, "usa_red")]),
    civil("books_magazines", "Livres empilés et magazines", "Stacked books and magazines", stand(8) + [
        (3, 8, 5, 9, 9.4, 11, "book_a"), (3.4, 9.4, 5.4, 9.4, 10.6, 10.6, "book_b"), (3, 10.6, 5.2, 8.4, 12, 10.4, "book_c"), (3.6, 12, 6, 8, 13, 10, "cream"),
        (10, 8, 4, 14, 8.3, 9, "usa_red"), (10.4, 8.3, 4.6, 14.4, 8.6, 9.6, "cyan"), (10, 8.6, 7, 14, 8.9, 12, "mustard")]),
    civil("digital_alarm_clock", "Réveil numérique", "Digital alarm clock", stand(10, "wood") + [
        (4, 10, 6, 12, 14, 10, "carbon"), (4.6, 10.6, 5.8, 11.4, 13.4, 6, "black"), (5.2, 11, 5.6, 6.6, 13, 5.8, "red"), (7, 11, 5.6, 7.6, 11.6, 5.8, "red"),
        (7, 12.4, 5.6, 7.6, 13, 5.8, "red"), (8, 11, 5.6, 9.4, 13, 5.8, "red"), (9.8, 11, 5.6, 11, 13, 5.8, "red"), (6.6, 14, 7, 9.4, 14.6, 9, "steel")], light=3),
    civil("perfume_bottles", "Parfums et flacons", "Perfume bottles", stand(10, "white", "chrome") + [
        (3, 10, 6, 6, 14, 9, "pink"), (4, 14, 7, 5, 16, 8, "gold"), (7, 10, 8, 9, 16, 10, "crystal"), (7.6, 16, 8.6, 8.4, 17, 9.4, "chrome"), (10, 10, 5, 13, 13, 8, "amethyst"),
        (11, 13, 6, 12, 14, 7, "black"), (10.6, 10, 9, 12.6, 15, 11, "mustard"), (11, 15, 9.4, 12.2, 16, 10.6, "carbon"), (4, 10, 10, 5.6, 12.4, 11.6, "cream")]),
    # ================================================== SALON, CHAMBRE, ENTRÉE
    civil("corner_sofa_grey", "Canapé d'angle gris", "Grey corner sofa", corner_sofa("gray", "mustard", "offwhite")),
    civil("corner_sofa_navy", "Canapé d'angle bleu marine", "Navy corner sofa", corner_sofa("navy_d", "coral", "cream")),
    civil("corner_sofa_beige", "Canapé d'angle beige", "Beige corner sofa", corner_sofa("sand", "teal", "brown")),
    civil("glass_coffee_table", "Table basse en verre, télécommande et mug", "Glass coffee table", [
        (1, 6, 2, 15, 7, 14, "glass"), (2, 0, 3, 3, 6, 4, "chrome"), (13, 0, 3, 14, 6, 4, "chrome"), (2, 0, 12, 3, 6, 13, "chrome"), (13, 0, 12, 14, 6, 13, "chrome"), (3, 2, 4, 13, 2.6, 12, "dwood"),
        (4, 7, 5, 5.6, 7.6, 10, "carbon"), (4.4, 7.6, 5.6, 5.2, 7.8, 6.4, "red"), (10, 7, 8, 12.4, 10, 10.4, "usa_red"), (10.4, 9.8, 8.4, 12, 10.1, 10, "brown"), (12.4, 7.8, 9, 13.2, 9.2, 9.6, "usa_red")]),
    civil("geometric_rug_blue", "Tapis géométrique bleu", "Blue geometric rug", rug("navy_d", "offwhite", "mustard"), passable=True),
    civil("geometric_rug_terra", "Tapis géométrique terre cuite", "Terracotta geometric rug", rug("tcotta", "cream", "teal"), passable=True),
    civil("arc_floor_lamp", "Lampadaire arc", "Arc floor lamp", [
        (10, 0, 10, 15, 1.4, 15, "carbon"), (12, 1.4, 12, 13, 24, 13, "chrome"), (9, 23, 9, 12, 24, 12, "chrome"), (6, 22, 6, 9, 23, 9, "chrome"), (2, 18, 2, 8, 21.6, 8, "carbon"), (3, 17.6, 3, 7, 18, 7, "lamp")], light=12),
    civil("laundry_basket", "Panier à linge", "Laundry basket", [
        (3, 0, 3, 13, 10, 13, "hay"), (2.6, 10, 2.6, 13.4, 11, 13.4, "tan"), (4, 10, 4, 10, 13, 9, "denim"), (8, 10, 7, 12, 12.4, 12, "white"), (4, 11, 9, 7, 12, 15, "red")]),
    civil("shoes_by_door", "Chaussures près de la porte", "Shoes by the door", [
        (1, 0, 1, 15, 0.6, 9, "khaki"), (2, 0.6, 2, 4.6, 2.6, 8, "white"), (5, 0.6, 2.4, 7.6, 2.6, 8.4, "white"), (2, 0.6, 2, 4.6, 1.2, 8, "red"), (5, 0.6, 2.4, 7.6, 1.2, 8.4, "red"),
        (9, 0.6, 2, 11.4, 3, 7, "leather"), (12, 0.6, 3, 14.4, 3, 8, "leather")], passable=True),
    civil("standing_mirror", "Miroir sur pied", "Standing mirror", [
        (3, 0, 7, 5, 1, 11, "brass"), (11, 0, 7, 13, 1, 11, "brass"), (3.6, 1, 8.4, 4.6, 28, 9.6, "brass"), (11.4, 1, 8.4, 12.4, 28, 9.6, "brass"), (4.6, 3, 8.6, 11.4, 27, 9.4, "ice"), (3.6, 27, 8.4, 12.4, 28.4, 9.6, "brass")]),
    civil("open_wardrobe", "Penderie coulissante entrouverte", "Half-open wardrobe", [
        (0, 0, 8, 1, 31, 16, "lwood"), (15, 0, 8, 16, 31, 16, "lwood"), (0, 0, 15, 16, 31, 16, "lwood"), (0, 30, 8, 16, 31, 16, "lwood"), (0, 0, 8, 16, 1, 16, "lwood"),
        (8, 1, 8, 15, 30, 9, "offwhite"), (9, 14, 7.6, 9.6, 18, 8, "steel"), (1, 25, 11.4, 8, 25.6, 12, "chrome"),
        (1.6, 13, 10, 3, 25, 14, "usa_blue"), (3.4, 11, 10, 4.8, 25, 14, "coral"), (5.2, 14, 10, 6.6, 25, 14, "carbon"), (7, 12, 10, 7.8, 25, 14, "cream"),
        (1, 5, 9, 8, 5.6, 15, "lwood"), (2, 1, 9, 4, 3, 14, "leather"), (5, 1, 9, 7, 3, 14, "black"), (2, 5.6, 10, 7, 8, 14, "denim")]),
    # ================================================== CUISINE ET SALLE DE BAIN
    civil("american_fridge", "Réfrigérateur américain", "American fridge", [
        (0, 0, 3, 16, 31, 16, "steel"), (0.4, 1, 2.4, 7.8, 30.4, 3, "chrome"), (8.2, 1, 2.4, 15.6, 30.4, 3, "chrome"), (6.4, 10, 1.4, 7.2, 24, 2.4, "slate"), (8.8, 10, 1.4, 9.6, 24, 2.4, "slate"),
        (1.6, 17, 2, 5, 22, 2.4, "carbon"), (2.2, 18, 1.8, 4.4, 20, 2, "cyan"), (10.6, 21, 2.2, 13.4, 24, 2.4, "paper"), (12, 17, 2.2, 14.4, 19.4, 2.4, "mustard"), (11, 23.4, 2, 11.8, 24.2, 2.2, "red"), (2, 26, 2.2, 4, 28, 2.4, "green")]),
    civil("oven_induction", "Four encastré et plaque à induction", "Oven and induction hob", [
        (0, 0, 2, 16, 14, 16, "white"), (0, 14, 1, 16, 15.6, 16, "slate"), (2, 15.6, 3, 7, 15.8, 8, "black"), (9, 15.6, 3, 14, 15.8, 8, "black"), (2, 15.6, 9.4, 7, 15.8, 14.4, "black"), (9, 15.6, 9.4, 14, 15.8, 14.4, "black"),
        (3.6, 15.8, 4.6, 5.4, 15.9, 6.4, "red"), (2, 3, 1.6, 14, 11, 2, "black"), (3, 4, 1.4, 13, 9.6, 1.6, "tube_glow"), (3, 11.6, 1, 13, 12.4, 2, "chrome"), (10, 15.8, 9.6, 13.6, 19, 13, "steel"), (13.6, 17, 10.8, 16, 17.8, 11.6, "carbon")], light=3),
    civil("toaster_kettle", "Grille-pain et bouilloire", "Toaster and kettle", [
        (0, 0, 3, 16, 13, 16, "offwhite"), (0, 13, 2, 16, 14.4, 16, "plank_dark"), (7.6, 2, 2.6, 8.4, 11, 3, "slate"), (2, 14.4, 6, 8, 18.4, 10, "chrome"), (3, 18.4, 7, 7, 18.6, 9, "black"), (3.6, 18.4, 7.4, 6.4, 19.6, 8.6, "bun"),
        (10, 14.4, 7, 14, 19.4, 11, "red"), (11, 19.4, 8, 13, 20.4, 10, "carbon"), (14, 16, 8.6, 15.4, 18.6, 9.4, "carbon"), (9, 17, 8.6, 10, 18.6, 9.4, "red")]),
    civil("dishes_counter", "Plan de travail et vaisselle", "Counter with dishes", [
        (0, 0, 3, 16, 13, 16, "offwhite"), (0, 13, 2, 16, 14.4, 16, "plank_dark"), (3.6, 9, 2.4, 4.4, 11, 3, "chrome"), (11.6, 9, 2.4, 12.4, 11, 3, "chrome"),
        (1.6, 14.4, 4, 7, 15, 9.4, "white"), (2, 15, 4.4, 6.6, 15.4, 9, "white"), (8, 14.4, 5, 10, 18, 7, "glass"), (10.6, 14.4, 6, 12.6, 18, 8, "glass"),
        (2, 14.4, 11, 9, 15.2, 15, "wood"), (3, 15.2, 12, 5, 16, 14, "leaf"), (10, 14.4, 10, 15, 16.4, 15, "brass"), (10.8, 16.4, 11, 12.4, 17.8, 12.6, "red"), (12.6, 16.4, 12, 14.2, 17.8, 13.6, "orange"), (11.6, 16.4, 13, 13, 17.6, 14.4, "yellow")]),
    civil("dining_chair", "Chaise de salle à manger", "Dining chair", [
        (3, 0, 3, 4.4, 8, 4.4, "wood"), (11.6, 0, 3, 13, 8, 4.4, "wood"), (3, 0, 11.6, 4.4, 19, 13, "wood"), (11.6, 0, 11.6, 13, 19, 13, "wood"), (3, 8, 3, 13, 9.4, 13, "wood"),
        (3.6, 9.4, 3.6, 12.4, 10.2, 11.4, "fabric_b"), (4.4, 13, 11.8, 11.6, 18, 12.8, "wood")]),
    civil("vanity_led_mirror", "Vasque et miroir lumineux", "Vanity with lit mirror", [
        (1, 0, 8, 15, 10, 16, "lwood"), (0.4, 10, 6, 15.6, 11.4, 16, "white"), (4, 11.4, 7, 12, 14, 13, "white"), (5, 13.6, 8, 11, 14.2, 12, "ice"), (7.4, 11.4, 13.4, 8.6, 17, 14.4, "chrome"), (7.4, 16, 11.4, 8.6, 17, 13.4, "chrome"),
        (2, 18, 15, 14, 30, 16, "lamp"), (3, 19, 14.6, 13, 29, 15, "ice"), (2, 11.4, 12, 4, 14.4, 14, "cyan"), (2.6, 14.4, 12.6, 3.2, 17.4, 13.2, "red"), (13, 11.4, 9, 14.6, 16, 10.6, "mint")], light=10),
    civil("towel_rack", "Porte-serviettes", "Towel rack", [
        (1, 16, 14, 15, 17, 15, "chrome"), (1, 14, 14, 2, 17, 16, "chrome"), (14, 14, 14, 15, 17, 16, "chrome"), (2.6, 6, 13.4, 7.4, 17.4, 15.6, "cyan"), (8.6, 8, 13.4, 13.4, 17.4, 15.6, "white"),
        (3, 1, 12, 13, 3, 16, "offwhite"), (3.6, 3, 12.6, 12.4, 4.6, 15.4, "teal")], passable=True),
    civil("walk_in_shower", "Douche à l'italienne vitrée", "Walk-in shower", [
        (0, 0, 0, 16, 1, 16, "slate"), (6, 1, 6, 10, 1.2, 10, "steel"), (15, 1, 0, 16, 28, 16, "glass"), (0, 26, 15, 6, 28, 16, "chrome"), (2.4, 24, 9, 7, 25, 13.6, "chrome"), (1, 6, 14.6, 2, 27, 15.6, "chrome"),
        (10, 10, 14, 14, 11, 16, "white"), (10.4, 11, 14.4, 11.8, 15, 15.6, "green"), (12.2, 11, 14.4, 13.6, 14, 15.6, "coral")], passable=True),
    # ================================================== PLANTES ET DÉCORATION
    civil("monstera_pot", "Monstera en pot", "Potted monstera", [
        (4, 0, 4, 12, 8, 12, "white"), (4.6, 8, 4.6, 11.4, 8.6, 11.4, "soil"), (7.4, 8, 7.4, 8.6, 18, 8.6, "dleaf"), (1, 16, 5, 8, 17, 12, "leaf"), (8, 20, 4, 15, 21, 11, "leaf"),
        (3, 24, 8, 11, 25, 15, "leaf"), (6, 13, 1, 12, 14, 7, "dleaf"), (2, 21, 2, 8, 22, 8, "dleaf"), (9, 12, 9, 15, 13, 14, "leaf")]),
    civil("ficus_tree", "Ficus en pot", "Potted ficus", [
        (4, 0, 4, 12, 7, 12, "tcotta"), (7.2, 7, 7.2, 8.8, 19, 8.8, "bark"), (3, 17, 4, 12, 24, 12, "leaf"), (5, 22, 3, 13, 29, 11, "moss"), (4, 26, 6, 11, 31, 13, "leaf"), (6, 15, 8, 11, 19, 13, "moss")]),
    civil("photo_frames", "Cadres photos de famille", "Family photo frames", [
        (1, 6, 15, 7, 13, 16, "plank_dark"), (2, 7, 14.8, 6, 12, 15, "cream"), (3, 8, 14.6, 5, 11, 14.8, "brown"), (8.6, 9, 15, 15, 14, 16, "brass"), (9.6, 10, 14.8, 14, 13, 15, "ice"),
        (10.6, 10, 14.6, 13, 12, 14.8, "denim"), (8, 2, 15, 13, 8, 16, "black"), (9, 3, 14.8, 12, 7, 15, "sand"), (10, 4, 14.6, 11, 6, 14.8, "coral")], passable=True),
    civil("abstract_art", "Tableau abstrait", "Abstract painting", [
        (0.4, 1, 15.2, 15.6, 15, 16, "carbon"), (1.4, 2, 15, 14.6, 14, 15.2, "cream"), (2, 7, 14.8, 8, 13, 15, "usa_red"), (7, 3, 14.7, 12, 9, 14.9, "usa_blue"), (10, 9, 14.6, 14, 12, 14.8, "mustard"),
        (3, 3, 14.6, 6, 5, 14.8, "black"), (2, 10.6, 14.5, 14, 11, 14.7, "black")], passable=True),
    civil("design_wall_clock", "Horloge murale design", "Design wall clock", [
        (3, 3, 15, 13, 13, 16, "black"), (4, 2, 15, 12, 14, 16, "black"), (4, 4, 14.8, 12, 12, 15, "white"), (7.6, 8, 14.6, 8.4, 11.4, 14.8, "black"), (8, 7.6, 14.5, 11, 8.4, 14.7, "black"), (7.6, 7.6, 14.3, 8.4, 8.4, 14.5, "red")], passable=True),
    civil("wall_air_conditioner", "Climatiseur mural", "Wall air conditioner", [
        (0, 7, 11, 16, 14, 16, "white"), (1, 6, 12, 15, 7, 15, "offwhite"), (1.6, 7.6, 10.8, 14.4, 8.4, 11, "slate"), (13, 11, 10.8, 14, 12, 11, "mint")], passable=True),
    # ================================================== MILITAIRE (bases uniquement)
    civil("locker_us_metal", "Armoire métallique US", "US steel locker", mil_locker("us_olive", "olive", False, "camo_g")),
    civil("locker_us_metal_open", "Armoire métallique US ouverte", "Open US steel locker", mil_locker("us_olive", "olive", True, "camo_g")),
    civil("locker_su_metal", "Armoire métallique soviétique", "Soviet steel locker", mil_locker("kaki_d", "slate", False, "soviet_green")),
    civil("locker_su_metal_open", "Armoire métallique soviétique ouverte", "Open Soviet steel locker", mil_locker("kaki_d", "slate", True, "soviet_green")),
    civil("barracks_table_set", "Table de chambrée", "Barracks table", stand(10, "slate", "steel", 0, 16, 2, 14) + [
        (2, 10, 4, 3.6, 10.2, 6.6, "white"), (4, 10, 5, 5.6, 10.3, 7.6, "white"), (2.6, 10.3, 6, 4.2, 10.5, 8.6, "cream"), (2, 10, 9, 8, 10.3, 13, "paper"), (2.4, 10.3, 9.4, 7.6, 10.4, 10, "black"),
        (6, 10, 4, 9, 11.6, 7, "steel"), (6.4, 11.6, 4.4, 8.6, 11.8, 6.6, "khaki"), (9.6, 10, 9, 11.4, 12, 10.8, "white"), (9.6, 12, 9, 11.4, 12.2, 10.8, "usa_blue"),
        (10, 10, 3.4, 15, 14, 6.6, "olive"), (10.6, 11, 3.2, 12.6, 13, 3.4, "black"), (13, 12, 3.2, 14, 13, 3.4, "brass"), (14, 14, 5, 14.4, 20, 5.4, "steel")]),
    civil("military_rucksack", "Sac à dos militaire", "Military rucksack", [
        (3, 0, 6, 13, 13, 12, "camo_g"), (4, 13, 6.6, 12, 15, 11.4, "khaki"), (4, 2, 4.4, 12, 8, 6, "olive"), (1.6, 2, 7, 3, 9, 11, "olive"), (13, 2, 7, 14.4, 9, 11, "olive"),
        (5, 0, 12, 6.4, 14, 13, "carbon"), (9.6, 0, 12, 11, 14, 13, "carbon"), (3, 15, 7, 13, 18, 11, "us_olive"), (7, 8.4, 4.2, 9, 10, 4.6, "carbon")]),
    civil("unit_pennant_us", "Fanion d'unité US", "US unit pennant", pennant("usa_blue", "star_white"), passable=True),
    civil("unit_pennant_su", "Fanion d'unité soviétique", "Soviet unit pennant", pennant("ussr_red", "gold"), passable=True),
    civil("wall_extinguisher", "Extincteur mural", "Wall extinguisher", [
        (5, 3, 11, 11, 15, 16, "red"), (6, 15, 12, 10, 17, 15, "red"), (7, 17, 12.6, 9, 19, 14.4, "carbon"), (7, 18, 10, 9, 19, 12.6, "carbon"), (10, 8, 10.4, 11.4, 17, 11.4, "black"), (6, 7, 10.8, 10, 11, 11, "paper"), (4, 2, 15, 12, 4, 16, "steel")], passable=True),
    civil("collective_sink", "Lavabos collectifs en inox", "Collective steel washbasin", [
        (0, 8, 8, 16, 12, 16, "steel"), (1, 11, 9, 7, 12.2, 14, "slate"), (9, 11, 9, 15, 12.2, 14, "slate"), (1, 0, 13, 2.4, 8, 15, "steel"), (13.6, 0, 13, 15, 8, 15, "steel"),
        (3.4, 12, 14.4, 4.6, 16, 15.6, "chrome"), (3.4, 15, 12, 4.6, 16, 14.4, "chrome"), (11.4, 12, 14.4, 12.6, 16, 15.6, "chrome"), (11.4, 15, 12, 12.6, 16, 14.4, "chrome"),
        (1, 19, 15.4, 7, 28, 16, "ice"), (9, 19, 15.4, 15, 28, 16, "ice"), (0, 17, 14, 16, 18, 16, "steel"), (7, 12, 13, 9, 13, 15, "cream")]),
    civil("officer_field_desk", "Bureau d'officier", "Officer's desk", [
        (0, 11, 3, 16, 12.6, 15, "plank_dark"), (0, 0, 4, 4, 11, 14, "plank_dark"), (14.6, 0, 4, 16, 11, 5.4, "steel"), (14.6, 0, 12.6, 16, 11, 14, "steel"), (1, 7, 3.6, 3, 8, 4, "brass"),
        (2, 12.6, 11, 3.4, 18, 12.4, "brass"), (1, 17, 9, 5, 19, 12.4, "soviet_green"), (2, 16.6, 9.6, 4, 17, 11, "lamp"), (5, 12.6, 4, 11, 12.8, 10, "paper"), (6, 12.8, 5, 9, 12.9, 6, "usa_red"), (7, 12.8, 7, 10, 12.9, 8, "usa_blue"),
        (11.4, 12.6, 10, 15, 16, 14, "olive"), (12, 13.4, 9.8, 13.6, 15, 10, "black"), (14.4, 16, 11, 14.8, 21, 11.4, "steel"), (12, 12.6, 4, 14, 15.4, 6, "white"), (12.4, 15.2, 4.4, 13.6, 15.4, 5.6, "brown")], light=10),
    civil("field_manual_shelf", "Étagère de manuels militaires", "Field manual shelf", [
        (0, 0, 9, 1.4, 28, 16, "olive"), (14.6, 0, 9, 16, 28, 16, "olive"), (0, 0, 9, 16, 1.4, 16, "olive"), (0, 9, 9, 16, 10.4, 16, "olive"), (0, 18, 9, 16, 19.4, 16, "olive"), (0, 26.6, 9, 16, 28, 16, "olive"),
        (2, 1.4, 10, 4, 8, 15, "khaki"), (4.2, 1.4, 10, 6, 7.4, 15, "brown"), (6.2, 1.4, 10, 8.6, 8.4, 15, "usa_blue"), (10, 1.4, 10, 14, 6, 15, "cardboard"),
        (2, 10.4, 10, 4.4, 17, 15, "dred"), (4.6, 10.4, 10, 6.4, 16.4, 15, "cream"), (6.6, 10.4, 10, 9, 17.4, 15, "khaki"), (9.2, 10.4, 10, 11, 15.8, 15, "dgreen"),
        (3, 19.4, 10, 6, 23, 15, "olive"), (8, 19.4, 10, 13, 25, 15, "slate"), (9, 21, 9.8, 12, 23, 10, "black")]),
]
