"""Flüssigkeiten und Gase. id | gas | farbe | FE je mB | deutsch | englisch"""
TEXT = """
rohoel | 0 | #2A2320 | 40 | Rohöl | Crude Oil
diesel | 0 | #C89A3A | 100 | Diesel | Diesel
naphtha | 0 | #D8C070 | 0 | Rohbenzin | Naphtha
schmierstoff | 0 | #A07A20 | 0 | Schmierstoff | Lubricant
biooel | 0 | #A8B83A | 80 | Bio-Öl | Bio Oil
alkohol | 0 | #E4E0F0 | 0 | Alkohol | Alcohol
metallsole | 0 | #6E8A8C | 0 | Metallsole | Metal Brine
schwefelsaeure | 0 | #E8DF3A | 0 | Schwefelsäure | Sulfuric Acid
salzsaeure | 0 | #C8E08A | 0 | Salzsäure | Hydrochloric Acid
natronlauge | 0 | #B8C8E8 | 0 | Natronlauge | Sodium Hydroxide Solution
flotationsmittel | 0 | #D8B8A0 | 0 | Schaummittel | Frothing Agent
kunstharz | 0 | #C87A2A | 0 | Flüssiges Kunstharz | Liquid Resin
fotolack | 0 | #B03A78 | 0 | Fotolack | Photoresist
aetzmittel | 0 | #6AC84A | 0 | Ätzmittel | Etchant
reinstwasser | 0 | #A8D8F8 | 0 | Reinstwasser | Ultrapure Water
kuehlmittel | 0 | #3AB8D8 | 0 | Kühlmittel | Coolant
fluessigstickstoff | 0 | #C8E8F8 | 0 | Flüssigstickstoff | Liquid Nitrogen
naehrloesung | 0 | #7AB84A | 0 | Nährlösung | Nutrient Solution
abwasser | 0 | #6A6A4A | 0 | Schlammwasser | Sludge Water
erdgas | 1 | #D8E8C8 | 60 | Erdgas | Natural Gas
biogas | 1 | #A8C87A | 60 | Biogas | Biogas
wasserstoff | 1 | #E8F0F8 | 50 | Wasserstoff | Hydrogen
sauerstoff | 1 | #B8D8F8 | 0 | Sauerstoff | Oxygen
stickstoff | 1 | #C8D0E8 | 0 | Stickstoff | Nitrogen
chlor | 1 | #C8E85A | 0 | Chlor | Chlorine
ammoniak | 1 | #A8E8D8 | 0 | Ammoniak | Ammonia
ethen | 1 | #E8D8B8 | 90 | Ethen | Ethylene
argon | 1 | #B89AE8 | 0 | Argon | Argon
plasma | 1 | #F080F0 | 0 | Plasma | Plasma
"""


def alle():
    """Liste von (id, gas, farbe, brennwert, de, en)."""
    out = []
    for z in TEXT.strip().splitlines():
        i, gas, f, b, de, en = [t.strip() for t in z.split("|")]
        out.append((i, gas == "1", f, int(b), de, en))
    return out
