"""Schreibt die Sprachdateien. Aufruf: python3 tools/lang.py"""
import json, pathlib
T = {
 'itemGroup.luftschloss': ('Luftschloss', 'Castle in the Air'),
 'item.luftschloss.blueprint': ('Bauplan', 'Blueprint'),
 'item.luftschloss.blueprint.empty': ('Noch leer', 'Still empty'),
 'item.luftschloss.blueprint.link': ('Material aus dem Lager bei %s', 'Materials from the storage at %s'),
 'item.luftschloss.blueprint.hint': ('Rechtsklick: Vorschau. Schleichen + Rechtsklick: Menü oder Kiste verbinden', 'Right-click: preview. Sneak + right-click: menu or link a chest'),
 'luftschloss.describe': ('%s, %s', '%s, %s'),
 'luftschloss.tab.templates': ('Vorlagen', 'Templates'), 'luftschloss.tab.adjust': ('Anpassen', 'Adjust'),
 'luftschloss.tab.draw': ('Zeichnen', 'Draw'), 'luftschloss.tab.material': ('Material', 'Materials'),
 'luftschloss.wish': ('Wunsch: „große schwarze Halle mit Rot“', 'Wish: "big black hall with red"'),
 'luftschloss.wish.known': ('Verstanden: %s, %s, %s, Stockwerke: %s', 'Understood: %s, %s, %s, floors: %s'),
 'luftschloss.wish.unknown': ('Das kenne ich nicht. Versuch zum Beispiel „moderne Halle mit Gelb, 21x31“.', 'I don\'t know that. Try "modern hall with yellow, 21x31".'),
 'luftschloss.place': ('Platzieren', 'Place'), 'luftschloss.place.tip': ('Zeigt das Gebäude durchsichtig in der Welt', 'Shows the building as a ghost in the world'),
 'luftschloss.undo': ('Rückgängig', 'Undo'), 'luftschloss.undo.tip': ('Baut dein letztes Gebäude wieder ab und gibt das Material zurück', 'Removes your latest building and returns the materials'),
 'luftschloss.width': ('Breite', 'Width'), 'luftschloss.diameter': ('Durchm.', 'Diameter'), 'luftschloss.depth': ('Tiefe', 'Depth'), 'luftschloss.floors': ('Stockwerke', 'Floors'),
 'luftschloss.accent': ('Akzentfarbe: %s', 'Accent color: %s'), 'luftschloss.accent.none': ('Keine Akzentfarbe', 'No accent color'),
 'luftschloss.roof': ('Dach: %s', 'Roof: %s'), 'luftschloss.roof.tip': ('Klick wechselt die Dachform', 'Click to change the roof shape'),
 'luftschloss.roof.auto': ('nach Stil', 'by style'), 'luftschloss.roof.gable': ('Sattel', 'gable'), 'luftschloss.roof.hip': ('Walm', 'hip'),
 'luftschloss.roof.steep': ('spitz', 'steep'), 'luftschloss.roof.flat': ('flach', 'flat'), 'luftschloss.roof.battlement': ('Zinnen', 'battlement'),
 'luftschloss.dice': ('Würfeln', 'Reroll'), 'luftschloss.dice.tip': ('Neue Variante mit gleichen Einstellungen', 'New variant with the same settings'),
 'luftschloss.option.furniture': ('Möbel', 'Furniture'), 'luftschloss.option.garden': ('Garten', 'Garden'), 'luftschloss.option.island': ('Schwebende Insel darunter', 'Floating island below'),
 'luftschloss.option.tower': ('Turm', 'Tower'), 'luftschloss.option.chimney': ('Schornstein (nicht bei modernen Stilen)', 'Chimney (not with modern styles)'), 'luftschloss.option.balcony': ('Balkon (ab 2 Stockwerken)', 'Balcony (from 2 floors)'),
 'luftschloss.option.no': ('%s: geht bei diesem Gebäude nicht', '%s: not available for this building'),
 'luftschloss.draw.floors': ('Stockwerke malen', 'Paint floors'), 'luftschloss.draw.floors.tip': ('Gebäude mit %s Stockwerken', 'Building with %s floors'),
 'luftschloss.draw.garden': ('Garten', 'Garden'), 'luftschloss.draw.pond': ('Teich', 'Pond'), 'luftschloss.draw.path': ('Weg', 'Path'),
 'luftschloss.draw.door': ('Tür: auf eine Außenwand klicken. Ohne Tür setzt die Mod selbst eine.', 'Door: click an outer wall. Without one the mod adds a door itself.'),
 'luftschloss.draw.erase': ('Radieren (geht auch mit der rechten Maustaste)', 'Erase (also with the right mouse button)'),
 'luftschloss.draw.back': ('Zurück', 'Undo'), 'luftschloss.draw.rect': ('Rechteck', 'Rectangle'), 'luftschloss.draw.brush': ('Freihand', 'Freehand'),
 'luftschloss.draw.mode.tip': ('Wechselt zwischen Rechteck aufziehen und frei malen', 'Switches between dragging rectangles and painting freely'),
 'luftschloss.draw.mirror.on': ('Spiegel: an', 'Mirror: on'), 'luftschloss.draw.mirror.off': ('Spiegel: aus', 'Mirror: off'),
 'luftschloss.draw.mirror.tip': ('Malt links und rechts gleichzeitig', 'Paints left and right at once'),
 'luftschloss.draw.back_side': ('Rückseite', 'Back'), 'luftschloss.draw.front': ('Vorderseite', 'Front'),
 'luftschloss.draw.help': ('Zieh hier ein Rechteck auf. Wände, Fenster, Treppen und Dach macht die Mod. Größere Zahlen werden höher.', 'Drag a rectangle here. The mod adds walls, windows, stairs and roof. Bigger numbers get taller.'),
 'luftschloss.material.free': ('Kostenlos', 'Free of charge'), 'luftschloss.material.linked': ('Inventar und verbundenes Lager', 'Inventory and linked storage'),
 'luftschloss.material.inventory': ('Aus deinem Inventar. Für mehr Platz: schleichen und mit dem Bauplan eine Kiste oder ein ME-Gerät anklicken.', 'From your inventory. For more room: sneak and click a chest or ME device with the blueprint.'),
 'luftschloss.blocks': ('Blöcke', 'blocks'),
 'luftschloss.hud.follow': ('Rechtsklick: festhalten   Linksklick: weg', 'Right-click: pin   Left-click: hide'),
 'luftschloss.hud.pinned': ('Rechtsklick: BAUEN   Linksklick: wieder lösen', 'Right-click: BUILD   Left-click: release'),
 'luftschloss.hud.turn': ('Schleichen + Mausrad: drehen', 'Sneak + scroll: rotate'),
 'luftschloss.hud.move': ('Pfeiltasten: schieben   Alt + Mausrad: Höhe', 'Arrow keys: move   Alt + scroll: height'),
 'luftschloss.started': ('Der Bau beginnt', 'Construction begins'), 'luftschloss.done': ('Fertig gebaut!', 'Building finished!'),
 'luftschloss.undoing': ('Wird abgebaut', 'Removing'), 'luftschloss.undone': ('Wieder abgebaut, das Material ist zurück', 'Removed, materials returned'),
 'luftschloss.nothing': ('Es gibt nichts rückgängig zu machen', 'Nothing to undo'),
 'luftschloss.missing': ('Baustelle wartet, es fehlt: %s', 'Site is waiting, missing: %s'),
 'luftschloss.missing_more': ('Baustelle wartet, es fehlt: %s und %s weitere Sorten', 'Site is waiting, missing: %s and %s more kinds'),
 'luftschloss.error.empty': ('Der Bauplan ist leer', 'The blueprint is empty'), 'luftschloss.error.busy': ('Es laufen schon vier Baustellen', 'Four sites are already running'),
 'luftschloss.error.height': ('Hier ist nicht genug Höhe', 'Not enough height here'),
 'luftschloss.link.ok': ('Verbunden: %s', 'Linked: %s'), 'luftschloss.link.bad': ('%s hat kein Lager, das der Bauplan nutzen kann', '%s has no storage the blueprint can use'),
 'luftschloss.configuration.free': ('Kostenlos bauen', 'Build for free'), 'luftschloss.configuration.build_seconds': ('Bauzeit in Sekunden', 'Build time in seconds'),
}
def group(prefix, rows):
    for key, de, en in rows: T[f'luftschloss.{prefix}.{key}'] = (de, en)
group('kind', [('house','Haus','House'),('villa','Villa','Villa'),('tower_house','Turm','Tower'),('castle','Burg','Castle'),('hall','Maschinenhalle','Machine hall'),('greenhouse','Gewächshaus','Greenhouse'),('windmill','Windmühle','Windmill'),('lighthouse','Leuchtturm','Lighthouse'),('temple','Tempel','Temple'),('pagoda','Pagode','Pagoda'),('pavilion','Pavillon','Pavilion'),('fountain','Brunnen','Fountain'),('bridge','Brücke','Bridge'),('tree','Großer Baum','Big tree'),('island_only','Schwebende Insel','Floating island'),('village','Dorf','Village'),('sketch','Eigene Zeichnung','Your drawing')])
group('style', [('modern','Modern Weiß','Modern white'),('mono','Modern Schwarz','Modern black'),('concrete','Modern Grau','Modern gray'),('colorful','Bunt','Colorful'),('timber','Fachwerk','Timber frame'),('nordic','Nordisch','Nordic'),('medieval','Mittelalter','Medieval'),('asian','Japanisch','Japanese'),('cherry','Kirschblüte','Cherry blossom'),('desert','Wüste','Desert'),('brick','Backstein','Brick'),('marble','Marmor','Marble'),('copper','Kupfer','Copper'),('dark','Düster','Dark'),('magic','Magisch','Magic')])
group('template', [('modern_house','Modernes Haus','Modern house'),('modern_villa','Moderne Villa','Modern villa'),('black_house','Schwarzes Haus','Black house'),('skyscraper','Hochhaus','Skyscraper'),('power_hall','Stromhalle','Power hall'),('storage_hall','Lagerhalle','Storage hall'),('ore_hall','Erzfabrik','Ore factory'),('machine_hall','Maschinenhalle','Machine hall'),('mob_hall','Mobhalle','Mob hall'),('color_hall','Bunte Halle','Colorful hall'),('magic_tower','Magierturm','Mage tower'),('farm','Gewächshaus','Greenhouse'),('castle','Ritterburg','Castle'),('modern_village','Modernes Dorf','Modern village'),('timber_house','Fachwerkhaus','Timber house'),('pagoda','Pagode','Pagoda'),('lighthouse','Leuchtturm','Lighthouse'),('build_island','Bauinsel','Building island')])
out = pathlib.Path(__file__).parent.parent / 'src/main/resources/assets/luftschloss/lang'
for i, name in enumerate(['de_de', 'en_us']):
    (out / f'{name}.json').write_text(json.dumps({k: v[i] for k, v in T.items()}, ensure_ascii=False, indent=2) + '\n')
