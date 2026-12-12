# AutoRynek (Fabric 1.21.11)

Skupuje z rynku nowo wystawione oferty tańsze niż Twój próg i wystawia je drożej.

## Build
JDK 21, Gradle 9.2+ (Loom 1.14):
    gradle wrapper --gradle-version 9.2.1
    ./gradlew build
Jar: build/libs/autorynek-1.2.0.jar -> folder mods (z Fabric API 0.141.1+1.21.11, Loader 0.18.4+).

## GUI (/ar gui albo Prawy Shift)
- Zakładka "Dodaj przedmiot": wpisz nazwę (np. miecz) albo wybierz kategorię, kliknij przedmiot,
  kliknij "Enchanty" (LPM +1 poziom, PPM -1; np. Naprawa + Wydajność 4), wpisz ceny i kliknij "Zapisz".
- Zakładka "Reguły": lista zapisanych reguł (klik = edycja, x = usuń).
- Zakładka "Kupowanie": komenda rynku (domyślnie /ah), komenda wystawiania, sloty sortowania i stron,
  opóźnienia, prowizja; przyciski "Otwórz rynek" i START/STOP.
- Klawisz F6 otwiera rynek komendą z ustawień (zmiana w Sterowanie > AutoRynek). Klawisz ] włącza/wyłącza bota.
- F8 w otwartym GUI rynku wypisuje sloty, itemy, enchanty i wykrytą cenę (do ustawienia slotów).
