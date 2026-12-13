![Battery Saver pro Galaxy Note10+ 5G – výchozí meze 30 až 80 %](screenshots/banner.svg)

<p align="center">
  <a href="https://github.com/RobertBenedikt/note10-battery/releases/latest/download/BatterySaver.apk"><img alt="Stáhnout APK" src="https://img.shields.io/badge/St%C3%A1hnout_APK-564AC5?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
  <a href="https://github.com/RobertBenedikt/note10-battery/releases/latest"><img alt="Aktuální vydání" src="https://img.shields.io/github/v/release/RobertBenedikt/note10-battery?style=for-the-badge&amp;label=Vyd%C3%A1n%C3%AD&amp;color=327995"></a>
</p>

<p align="center">
  <a href="#prvn%C3%AD-spu%C5%A1t%C4%9Bn%C3%AD">První spuštění</a> · <a href="update.json">SHA-256</a> · <a href="https://github.com/RobertBenedikt/note10-battery/releases">Všechna vydání</a>
</p>

## Jak Battery Saver funguje

Necháváte telefon celý den na nabíječce? Zvolte si, při kolika procentech se nabíjení zastaví a kdy se zase obnoví. **Kabel může zůstat připojený.** Během pauzy běží telefon na baterii.

| 🔋 Obnovení | ⏸ Pozastavení | 🌡 Teplotní ochrana |
| :--- | :--- | :--- |
| Při **30 %** se nabíjení znovu povolí. | Při **80 %** se nabíjení zastaví. | Při **40 °C** začne pauza, která trvá do ochlazení na **36 °C**. |

## Přímo z telefonu

Na snímcích z Galaxy Note10+ je vlastní profil **20–80 %**. Kliknutím na snímek ho otevřete samostatně.

| Přehled baterie | Profil nabíjení | Nastavení |
| :---: | :---: | :---: |
| [![Stav baterie, proud, teplota a napětí](screenshots/Note10-0.png)](screenshots/Note10-0.png) | [![Vlastní profil se sbalenými posuvníky](screenshots/Note10-1.png)](screenshots/Note10-1.png) | [![Kontrola aktualizací a diagnostika](screenshots/Note10-2.png)](screenshots/Note10-2.png) |
| Nabití a živé hodnoty | Nastavitelné meze | Aktualizace z GitHubu |

## První spuštění

**Podporované zařízení** je Samsung Galaxy Note10+ 5G (`d2x`, SM-N976B nebo SM-N976N) s Androidem 14 a rootem. Aplikaci jsme vyzkoušeli na /e/OS. Telefon musí podporovat přepínač `batt_slate_mode`.

1. [Stáhněte BatterySaver.apk](https://github.com/RobertBenedikt/note10-battery/releases/latest/download/BatterySaver.apk) a nainstalujte ji. Vypněte ostatní regulátory nabíjení.
2. V Magisku otevřete **Superuživatel** a povolte **Battery Saver Note10+**. Root poskytuje plný přístup k telefonu, proto ho udělte pouze aplikaci, které důvěřujete.
3. Klepněte na **Upravit profil a meze**, vyberte **Vlastní** a rozbalte **Meze nabíjení**. Nastavte obě hodnoty, zapněte dohled a povolte oznámení.

> [!IMPORTANT]
> Před odinstalací nebo odebráním rootu vypněte dohled a ověřte, že telefon nabíjí. Pokud aplikace během pauzy ztratí root, může napájení zůstat vypnuté. V takovém případě telefon restartujte.

## Aktualizace

Při dostupném připojení aplikace každých šest hodin kontroluje [update.json](update.json). Android může kontrolu odložit. V **Nastavení** ji můžete spustit ručně nebo automatické kontroly vypnout.

Před instalací aplikace ověří SHA-256, název balíčku, vyšší verzi a shodný podpis APK. Android může vyžadovat povolení instalací z tohoto zdroje nebo potvrzení instalace.

<details>
<summary><strong>Pro vývojáře · Sestavení a podpis APK</strong></summary>

Vyžaduje JDK 21 nebo 25, Android SDK 35, Build Tools 35.0.0, zip, Python 3 a OpenSSL.

```bash
export BT="$ANDROID_HOME/build-tools/35.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
java com.sun.tools.javac.Main -d tests Test.java Rules.java
java -ea -cp tests cz.baterie.straz.note10.Test
bash build.sh
```

Výstupy out/BatterySaver.apk a out/update.json patří do kořene repozitáře ve stejném vydání. Vlastní sestavení vytvoří nový podpis v .signing, pokud není zadaný KEY_DIR s existujícím klíčem. Klíč i heslo uchovávejte mimo veřejný repozitář.

</details>

## Autoři a poděkování

![Developed with OpenAI Codex](https://img.shields.io/badge/Developed_with-OpenAI_Codex-412991?logo=openai&logoColor=white)

Samostatná aplikace navazuje na [Battery Saver](https://github.com/RobertBenedikt/batteryserver). Používá vlastní balíček `cz.baterie.straz.note10`.

- **Robert Benedikt** – Tvůrce a správce projektu, architektura a požadavky.
- **OpenAI Codex (GPT-6)** – Vývoj softwaru s podporou AI, implementace, bezpečnostní kontrola, testování a dokumentace.

*Projekt vznikl ve spolupráci Roberta Benedikta a OpenAI Codex.*
