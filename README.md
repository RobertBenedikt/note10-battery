# Battery Saver Note10+

![Developed with OpenAI Codex](https://img.shields.io/badge/Developed_with-OpenAI_Codex-412991?logo=openai&logoColor=white)

**[Stáhnout APK · Download APK](https://raw.githubusercontent.com/RobertBenedikt/note10-battery/refs/heads/main/BatterySaver.apk?version=15)** · [SHA-256](update.json) · Android 14 · CZ UI

**Robert Benedikt** · Nezávislý komunitní projekt.

Samostatná aplikace pro řízení nabíjení na rootnutém Galaxy Note10+ 5G vychází z [Battery Saver](https://github.com/RobertBenedikt/batteryserver).

![Přehled](screenshots/Note10-0.png) ![Profil](screenshots/Note10-1.png) ![Nastavení](screenshots/Note10-2.png)

## Pro koho je určená

Galaxy Note10+ 5G (d2x, Android 14, SM-N976B nebo SM-N976N) s rootem. Vyzkoušeno na /e/OS. Telefon musí podporovat přepínač batt_slate_mode. Aplikace má samostatný balíček cz.baterie.straz.note10.

## Použití

1. Vypněte ostatní regulátory nabíjení. V Magisku povolte aplikaci přístup superuživatele jen pokud jí důvěřujete. Root dává plný přístup k zařízení.
2. Klepněte na profil, vyberte Vlastní a rozbalte Meze nabíjení. Výchozí hodnoty jsou 30 a 80 %. Zapněte dohled a povolte oznámení.
3. Na horní mezi se napájení pozastaví a telefon běží na baterii. Na dolní se nabíjení znovu povolí. Při 40 °C se uplatní teplotní pauza do 36 °C.
4. Před odinstalací nebo odebráním rootu vypněte dohled a ověřte nabíjení. Při ztrátě oprávnění během pauzy může napájení zůstat vypnuté. V takovém případě telefon restartujte.

## Aktualizace a sestavení

Každých šest hodin při dostupném připojení aplikace kontroluje update.json ve větvi main v RobertBenedikt/note10-battery. Android může úlohu odložit. Aplikace ověřuje SHA-256, název balíčku, vyšší verzi a shodný podpis BatterySaver.apk. V Nastavení lze kontroly vypnout nebo spustit ručně. Android může vyžadovat povolení instalací z tohoto zdroje nebo potvrzení instalace.

Vyžaduje JDK 21 nebo 25, Android SDK 35, Build Tools 35.0.0, zip, Python 3 a OpenSSL.

```bash
export BT="$ANDROID_HOME/build-tools/35.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
java com.sun.tools.javac.Main -d tests Test.java Rules.java
java -ea -cp tests cz.baterie.straz.note10.Test
bash build.sh
```

Výstupy out/BatterySaver.apk a out/update.json patří do kořene repozitáře ve stejném vydání. Vlastní sestavení vytvoří nový podpis v .signing, pokud není zadaný KEY_DIR s existujícím klíčem. Klíč i heslo uchovávejte mimo veřejný repozitář.


## Autoři a poděkování

- **Robert Benedikt** – Tvůrce a správce projektu, architektura a požadavky.
- **OpenAI Codex (GPT-6)** – Vývoj softwaru s podporou AI, implementace, bezpečnostní kontrola, testování a dokumentace.

*Projekt vznikl ve spolupráci Roberta Benedikta a OpenAI Codex.*
